package br.com.lab.banco.transferencia;

import br.com.lab.banco.evento.TransferenciaConcluida;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implementa as regras de criação e consulta de transferências.
 *
 * <p>Persiste a transferência e o evento de outbox na mesma transação.
 * O registro do outbox é publicado posteriormente pelo
 * {@link br.com.lab.banco.outbox.OutboxRelay}, garantindo consistência entre o
 * banco e o Kafka.</p>
 */
@Service
public class TransferenciaService {

    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;

    public TransferenciaService(JdbcTemplate jdbc, ObjectMapper mapper) {
        this.jdbc = jdbc;
        this.mapper = mapper;
    }

    /**
     * Cria uma transferência e seu evento de outbox.
     *
     * <p>A chave de idempotência evita duplicação de operações. A transferência
     * e o evento são gravados em uma única transação; nenhum dos dois deve
     * existir isoladamente em caso de sucesso ou falha da operação.</p>
     *
     * @param idempotencyKey chave única da solicitação
     * @param req dados da conta de origem, destino e valor
     * @return transferência criada ou previamente registrada
     * @throws IllegalStateException se o evento não puder ser serializado
     */
    @Transactional
    public TransferenciaResponse criar(String idempotencyKey, TransferenciaRequest req) {
        var existente = buscarPorChave(idempotencyKey);
        if (existente.isPresent()) {
            return existente.get();
        }

        UUID id = UUID.randomUUID();
        jdbc.update("""
                insert into transferencia (id, idempotency_key, conta_origem, conta_destino, valor)
                values (?, ?, ?, ?, ?)""",
                id, idempotencyKey, req.contaOrigem(), req.contaDestino(), req.valor());

        var evento = new TransferenciaConcluida(UUID.randomUUID(), id,
                req.contaOrigem(), req.contaDestino(), req.valor(), Instant.now());

        jdbc.update("""
                insert into outbox_event (id, aggregate_id, tipo, payload)
                values (?, ?, ?, ?)""",
                evento.eventId(), req.contaOrigem(), "TransferenciaConcluida", toJson(evento));

        return new TransferenciaResponse(id, req.contaOrigem(), req.contaDestino(), req.valor());
    }

    public Optional<TransferenciaResponse> buscarPorChave(String idempotencyKey) {
        return jdbc.query("""
                select id, conta_origem, conta_destino, valor
                from transferencia where idempotency_key = ?""",
                (rs, i) -> new TransferenciaResponse(
                        rs.getObject("id", UUID.class),
                        rs.getString("conta_origem"),
                        rs.getString("conta_destino"),
                        rs.getBigDecimal("valor")),
                idempotencyKey).stream().findFirst();
    }

    private String toJson(Object o) {
        try {
            return mapper.writeValueAsString(o);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }
}
