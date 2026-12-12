package br.com.lab.banco.extrato;

import br.com.lab.banco.config.KafkaConfig;
import br.com.lab.banco.evento.TransferenciaConcluida;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Consumidor Kafka responsável por registrar transferências no extrato.
 *
 * <p>Processa eventos do tópico principal definido em
 * {@link br.com.lab.banco.config.KafkaConfig#TOPICO}. O processamento é
 * idempotente e usa a mesma transação para marcar o evento como processado e
 * criar os lançamentos de débito e crédito.</p>
 */
@Component
public class ExtratoConsumer {

    private static final Logger log = LoggerFactory.getLogger(ExtratoConsumer.class);

    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;

    public ExtratoConsumer(JdbcTemplate jdbc, ObjectMapper mapper) {
        this.jdbc = jdbc;
        this.mapper = mapper;
    }

    /**
     * Consome uma transferência concluída e atualiza o extrato.
     *
     * <p>JSON inválido interrompe o processamento e ativa a política de retries
     * configurada em {@code KafkaConfig}. Quando um evento já foi registrado em
     * {@code processed_event}, a entrega é considerada duplicada e ignorada.</p>
     *
     * @param payload evento serializado em JSON
     * @throws JsonProcessingException se o payload não puder ser convertido
     */
    @KafkaListener(topics = KafkaConfig.TOPICO)
    @Transactional
    public void consumir(String payload) throws JsonProcessingException {
        // JSON inválido lança exceção aqui -> retries -> DLT (ver KafkaConfig)
        TransferenciaConcluida ev = mapper.readValue(payload, TransferenciaConcluida.class);

        // CONSUMIDOR IDEMPOTENTE: registra o eventId e o extrato na mesma transação.
        // Se o eventId já existe, é duplicata e não faz nada.
        int inseridos = jdbc.update(
                "insert into processed_event (event_id) values (?) on conflict do nothing", ev.eventId());
        if (inseridos == 0) {
            log.info("Evento {} duplicado, ignorado", ev.eventId());
            return;
        }

        jdbc.update("insert into extrato_entry (event_id, conta, tipo, valor) values (?, ?, 'DEBITO', ?)",
                ev.eventId(), ev.contaOrigem(), ev.valor());
        jdbc.update("insert into extrato_entry (event_id, conta, tipo, valor) values (?, ?, 'CREDITO', ?)",
                ev.eventId(), ev.contaDestino(), ev.valor());
        log.info("Evento {} processado", ev.eventId());
    }
}
