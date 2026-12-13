package br.com.lab.banco.transferencia.infrastructure.persistence;

import br.com.lab.banco.transferencia.application.ChaveDuplicadaException;
import br.com.lab.banco.transferencia.application.TransferenciaRepository;
import br.com.lab.banco.transferencia.domain.Transferencia;
import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Adaptador de saída: implementa a porta de transferências com JDBC.
 */
@Repository
class JdbcTransferenciaRepository implements TransferenciaRepository {

    private final JdbcTemplate jdbc;

    JdbcTransferenciaRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Transferencia> buscarPorChave(String idempotencyKey) {
        return jdbc.query("""
                select id, conta_origem, conta_destino, valor
                from transferencia where idempotency_key = ?""",
                (rs, i) -> new Transferencia(
                        rs.getObject("id", UUID.class),
                        rs.getString("conta_origem"),
                        rs.getString("conta_destino"),
                        rs.getBigDecimal("valor")),
                idempotencyKey).stream().findFirst();
    }

    @Override
    public void salvar(String idempotencyKey, Transferencia t) {
        try {
            jdbc.update("""
                    insert into transferencia (id, idempotency_key, conta_origem, conta_destino, valor)
                    values (?, ?, ?, ?, ?)""",
                    t.id(), idempotencyKey, t.contaOrigem(), t.contaDestino(), t.valor());
        } catch (DuplicateKeyException e) {
            // traduz o erro do banco para uma exceção da aplicação
            throw new ChaveDuplicadaException(idempotencyKey);
        }
    }
}