# Lab Kafka: transferências com Outbox, consumidor idempotente e DLQ

Fluxo:

```
POST /transferencias ──► [transferencia + outbox_event] (1 transação, Postgres)
                                   │
                          OutboxScheduler -> PublicarEventosPendentes (a cada 1s)
                                   ▼
                     Kafka: transferencia-concluida (3 partições, chave = conta)
                                   ▼
                     ExtratoConsumer ──► processed_event + extrato_entry (idempotente)
                                   ╰─ erro ─► 3 retries ─► transferencia-concluida.DLT
```

## Estrutura (hexagonal)

Cada módulo tem três camadas. A regra: **as setas de dependência apontam para dentro**.
`infrastructure` conhece `application`, que conhece `domain`. Nunca o contrário.

```
transferencia/
  domain/           Transferencia (Java puro, com as regras de negócio)
  application/      TransferenciaService (caso de uso, dono da transação)
                    TransferenciaRepository   <- PORTA de saída (interface)
                    CriarTransferenciaCommand, ChaveDuplicadaException
  infrastructure/
    web/            TransferenciaController (adaptador de ENTRADA, REST),
                    TransferenciaRequest, ApiExceptionHandler
    persistence/    JdbcTransferenciaRepository <- adaptador de SAÍDA (JDBC)

outbox/
  domain/           EventoOutbox
  application/      PublicarEventosPendentes (caso de uso do relay)
                    OutboxRepository, PublicadorDeEventos   <- portas
  infrastructure/   JdbcOutboxRepository, KafkaPublicadorDeEventos (adaptadores de saída)
                    OutboxScheduler (adaptador de entrada: gatilho por tempo)

extrato/
  domain/           EntradaExtrato, TipoEntrada
  application/      ExtratoService (consumidor idempotente) + ExtratoRepository (porta)
  infrastructure/   kafka/ExtratoConsumer (entrada), web/ExtratoController (entrada),
                    persistence/JdbcExtratoRepository (saída)
```

Para trocar o Postgres por Mongo no extrato, você escreve um `MongoExtratoRepository` que implementa
`ExtratoRepository`. O `ExtratoService` não muda.

Observação pragmática: os casos de uso usam `@Service` e `@Transactional` do Spring. Hexagonal
estrito evitaria isso na camada `application`, mas é um compromisso comum em projetos Spring.

## Testes

```bash
mvn test
```

Os testes unitários não usam Spring, banco nem Kafka. Usam fakes em memória das portas para verificar as
regras do domínio, idempotência da criação, publicação da outbox e processamento idempotente do extrato.

## Como rodar

Requisitos: Java 21, Maven, Docker.

O Postgres do lab usa a porta **5433** (e não a 5432) para não conflitar com outros Postgres na sua máquina.

```bash
docker compose up -d
mvn spring-boot:run
```

## Swagger / OpenAPI

Com a aplicação em execução, acesse a interface interativa em
[`http://localhost:8080/swagger-ui/index.html`](http://localhost:8080/swagger-ui/index.html).
O documento OpenAPI está disponível em `http://localhost:8080/v3/api-docs`.

## Experimentos

> No Git Bash (Windows), se um `docker exec ... /opt/kafka/...` falhar com "no such file",
> prefixe o comando com `MSYS_NO_PATHCONV=1` ou use `//opt/kafka/...` (barra dupla).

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
# Ctrl+C para sair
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

## Limitações propositais (e como seriam em produção)

- Um único app faz papel de dois serviços. Em produção, o consumidor teria seu próprio banco.
- O relay roda em polling. Com várias instâncias, use `select ... for update skip locked` ou CDC (Debezium).
- Sem saldo/débito real nem Schema Registry. Os eventos são JSON simples.
- Retry com `FixedBackOff`. Em produção, prefira backoff exponencial e tópicos de retry.
- O extrato usa Postgres. No projeto completo seria um modelo de leitura em MongoDB.
- Não há testes de integração com banco real: o `on conflict do nothing` e a `UNIQUE` de
  `idempotency_key` só são exercitados de verdade com Postgres (Testcontainers).
