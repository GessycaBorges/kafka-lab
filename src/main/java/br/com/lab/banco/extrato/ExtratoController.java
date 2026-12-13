package br.com.lab.banco.extrato;

import java.util.List;
import java.util.Map;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * Expõe o endpoint de consulta do extrato das contas.
 */
@RestController
@Tag(name = "Extrato", description = "Consulta de lançamentos por conta")
public class ExtratoController {

    private final JdbcTemplate jdbc;

    public ExtratoController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Consulta os lançamentos registrados para uma conta.
     *
     * @param conta identificador da conta
     * @return lançamentos de débito ou crédito em ordem de inserção
     */
    @GetMapping("/extrato/{conta}")
    @Operation(summary = "Consultar extrato", description = "Retorna os lançamentos da conta em ordem de inserção.")
    public List<Map<String, Object>> extrato(@PathVariable String conta) {
        return jdbc.queryForList(
                "select tipo, valor, criado_em from extrato_entry where conta = ? order by id", conta);
    }
}
