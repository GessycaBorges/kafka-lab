# Lab Kafka: transferências com Outbox, consumidor idempotente e DLQ

Fluxo:

```
POST /transferencias ──► [transferencia + outbox_event] (1 transação, Postgres)
                                   │
                          OutboxRelay (a cada 1s)
                                   ▼
                     Kafka: transferencia-concluida (3 partições, chave = conta)
                                   ▼
                     ExtratoConsumer ──► processed_event + extrato_entry (idempotente)
                                   ╰─ erro ─► 3 retries ─► transferencia-concluida.DLT
```

## Como rodar

Requisitos: Java 21, Maven, Docker.

```bash
docker compose up -d
mvn spring-boot:run
```

## Experimentos

### 1. Fluxo feliz
```bash
curl -i -X POST localhost:8080/transferencias \
  -H 'Content-Type: application/json' -H 'Idempotency-Key: abc-1' \
  -d '{"contaOrigem":"CONTA-A","contaDestino":"CONTA-B","valor":100.00}'

curl localhost:8080/extrato/CONTA-A
curl localhost:8080/extrato/CONTA-B
```
Veja nos logs: evento publicado pelo relay e depois processado pelo consumidor.

### 2. Idempotência na API
Repita exatamente o curl acima (mesmo `Idempotency-Key`). Resultado: mesma transferência devolvida, nenhuma linha nova.
```bash
docker exec -it postgres psql -U banco -d banco -c "select count(*) from transferencia;"
```

### 3. Outbox: o banco de dados não perde evento se o Kafka cair
```bash
docker stop kafka
# faça um POST com Idempotency-Key novo: a API continua respondendo 201
docker exec -it postgres psql -U banco -d banco \
  -c "select id, publicado_em from outbox_event order by criado_em;"   # publicado_em = null
docker start kafka
# em segundos o relay publica e o consumidor atualiza o extrato
```
Sem outbox (salvar e depois publicar), esse cenário deixaria o saldo alterado e o evento perdido.

### 4. Entrega duplicada: consumidor idempotente
Copie um payload da outbox e envie duas vezes:
```bash
docker exec -it postgres psql -U banco -d banco -Atc "select payload from outbox_event limit 1;"

docker exec -i kafka /opt/kafka/bin/kafka-console-producer.sh \
  --bootstrap-server localhost:9092 --topic transferencia-concluida \
  --property parse.key=true --property key.separator='|'
# digite duas vezes:  CONTA-A|{...payload copiado...}
```
O log mostra "duplicado, ignorado" e o extrato não muda.

### 5. Mensagem venenosa e DLQ
```bash
docker exec -i kafka /opt/kafka/bin/kafka-console-producer.sh \
  --bootstrap-server localhost:9092 --topic transferencia-concluida \
  --property parse.key=true --property key.separator='|'
# digite:  CONTA-A|isso-nao-e-json

docker exec -it kafka /opt/kafka/bin/kafka-console-consumer.sh \
  --bootstrap-server localhost:9092 --topic transferencia-concluida.DLT --from-beginning
```
O consumidor tenta 3 vezes, manda para a DLT e segue processando as próximas mensagens (a partição não trava).

### 6. Partições, ordem e lag
```bash
docker exec -it kafka /opt/kafka/bin/kafka-topics.sh \
  --bootstrap-server localhost:9092 --describe --topic transferencia-concluida

docker exec -it kafka /opt/kafka/bin/kafka-consumer-groups.sh \
  --bootstrap-server localhost:9092 --describe --group extrato
```
Coluna `LAG` = mensagens que o grupo ainda não consumiu. É a métrica mais vigiada em Kafka.

## Configuração Kafka

A configuração está em `br/com/lab/banco/config/KafkaConfig.java`.

- `transferencia-concluida`: tópico principal das transferências concluídas, criado com 3 partições e 1 réplica.
- `transferencia-concluida.DLT`: tópico de mensagens não processáveis, criado com 3 partições e 1 réplica.
- Política de erro: a mensagem falha uma vez e é tentada mais 3 vezes, com 1 segundo de intervalo. Persistindo o erro, a mensagem é publicada na DLT pelo `DeadLetterPublishingRecoverer`.

O consumidor pode configurar listeners no tópico principal com `KafkaConfig.TOPICO`. A chave usada nas publicações é o identificador da conta, portanto eventos da mesma conta chegam à mesma partição e mantêm sua ordem.

## Limitações propositais (e como seriam em produção)

- Um único app faz papel de dois serviços. Em produção, o consumidor teria seu próprio banco.
- O relay roda em polling. Com várias instâncias, use `select ... for update skip locked` ou CDC (Debezium).
- Sem saldo/débito real nem Schema Registry. Os eventos são JSON simples.
- Retry com `FixedBackOff`. Em produção, prefira backoff exponencial e tópicos de retry.
