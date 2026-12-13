package br.com.lab.banco.extrato.infrastructure.web;

import br.com.lab.banco.extrato.application.ExtratoService;
import br.com.lab.banco.extrato.domain.EntradaExtrato;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * Adaptador de entrada: expõe a consulta do extrato das contas.
 */
@RestController
public class ExtratoController {

    private final ExtratoService service;

    public ExtratoController(ExtratoService service) {
        this.service = service;
    }

    /**
     * Consulta os lançamentos de uma conta, em ordem de inserção.
     *
     * @param conta identificador da conta
     */
    @GetMapping("/extrato/{conta}")
    public List<EntradaExtrato> extrato(@PathVariable String conta) {
        return service.consultar(conta);
    }
}