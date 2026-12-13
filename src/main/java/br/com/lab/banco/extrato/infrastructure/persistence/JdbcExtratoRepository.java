package br.com.lab.banco.extrato.infrastructure.persistence;

import br.com.lab.banco.extrato.application.ExtratoRepository;
import br.com.lab.banco.extrato.domain.EntradaExtrato;
import br.com.lab.banco.extrato.domain.TipoEntrada;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Adaptador de saída: implementa o extrato com JDBC.
 */
@Repository
class JdbcExtratoRepository implements ExtratoRepository {

    private final JdbcTemplate jdbc;

    JdbcExtratoRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public boolean registrarEventoProcessado(UUID eventId) {
        // on conflict do nothing: em caso de duplicata não gera erro nem invalida a transação
        return jdbc.update(
                "insert into processed_event (event_id) values (?) on conflict do nothing", eventId) == 1;
    }

    @Override
    public void adicionarEntrada(UUID eventId, String conta, TipoEntrada tipo, BigDecimal valor) {
        jdbc.update("insert into extrato_entry (event_id, conta, tipo, valor) values (?, ?, ?, ?)",
                eventId, conta, tipo.name(), valor);
    }

    @Override
    public List<EntradaExtrato> consultar(String conta) {
        return jdbc.query("""
                select tipo, valor, criado_em from extrato_entry
                where conta = ? order by id""",
                (rs, i) -> new EntradaExtrato(
                        TipoEntrada.valueOf(rs.getString("tipo")),
                        rs.getBigDecimal("valor"),
                        rs.getObject("criado_em", OffsetDateTime.class).toInstant()),
                conta);
    }
}