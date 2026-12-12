package br.com.lab.banco.outbox;

import br.com.lab.banco.config.KafkaConfig;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Publica eventos pendentes da tabela de outbox no Kafka.
 *
 * <p>Executado periodicamente a cada segundo, consulta no máximo cem eventos
 * ainda não publicados. A entrega segue semântica de
 * <strong>at-least-once</strong>: uma falha entre o envio e a atualização do
 * registro pode produzir uma nova entrega. Por isso o consumidor deve ser
 * idempotente.</p>
 */
@Component
public class OutboxRelay {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);

    private record Pendente(UUID id, String aggregateId, String payload) {
    }

    private final JdbcTemplate jdbc;
    private final KafkaTemplate<String, String> kafka;

    public OutboxRelay(JdbcTemplate jdbc, KafkaTemplate<String, String> kafka) {
        this.jdbc = jdbc;
        this.kafka = kafka;
    }

    /**
     * Busca e publica eventos pendentes em ordem de criação.
     *
     * <p>A chave da mensagem é o identificador da conta de origem. Eventos da
     * mesma conta são enviados à mesma partição, preservando a ordem. Ao
     * encontrar uma falha do Kafka, a execução interrompe o lote atual para não
     * ultrapassar a ordem dos eventos pendentes.</p>
     */
    @Scheduled(fixedDelay = 1000)
    public void publicar() {
        List<Pendente> pendentes = jdbc.query("""
                select id, aggregate_id, payload from outbox_event
                where publicado_em is null
                order by criado_em
                limit 100""",
                (rs, i) -> new Pendente(
                        rs.getObject("id", UUID.class),
                        rs.getString("aggregate_id"),
                        rs.getString("payload")));

        for (Pendente p : pendentes) {
            try {
                // chave = id da conta: eventos da mesma conta vão para a mesma partição (ordem preservada)
                kafka.send(KafkaConfig.TOPICO, p.aggregateId(), p.payload()).get(5, TimeUnit.SECONDS);
                jdbc.update("update outbox_event set publicado_em = now() where id = ?", p.id());
                log.info("Evento {} publicado", p.id());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (Exception e) {
                // Para no primeiro erro para não furar a ordem. Tenta de novo no próximo ciclo.
                log.warn("Kafka indisponível, {} eventos continuam pendentes: {}", pendentes.size(), e.toString());
                return;
            }
        }
    }
}
