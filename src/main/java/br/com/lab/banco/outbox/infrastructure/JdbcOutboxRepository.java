package br.com.lab.banco.outbox.infrastructure;

import br.com.lab.banco.outbox.application.OutboxRepository;
import br.com.lab.banco.outbox.domain.EventoOutbox;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Adaptador de saída: implementa o outbox com JDBC.
 */
@Repository
class JdbcOutboxRepository implements OutboxRepository {

    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;

    JdbcOutboxRepository(JdbcTemplate jdbc, ObjectMapper mapper) {
        this.jdbc = jdbc;
        this.mapper = mapper;
    }

    @Override
    public void registrar(UUID eventId, String aggregateId, String tipo, Object evento) {
        jdbc.update("""
                insert into outbox_event (id, aggregate_id, tipo, payload)
                values (?, ?, ?, ?)""",
                eventId, aggregateId, tipo, toJson(evento));
    }

    @Override
    public List<EventoOutbox> buscarPendentes(int limite) {
        return jdbc.query("""
                select id, aggregate_id, payload from outbox_event
                where publicado_em is null
                order by criado_em
                limit ?""",
                (rs, i) -> new EventoOutbox(
                        rs.getObject("id", UUID.class),
                        rs.getString("aggregate_id"),
                        rs.getString("payload")),
                limite);
    }

    @Override
    public void marcarPublicado(UUID eventId) {
        jdbc.update("update outbox_event set publicado_em = now() where id = ?", eventId);
    }

    private String toJson(Object o) {
        try {
            return mapper.writeValueAsString(o);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }
}