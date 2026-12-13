package br.com.lab.banco.transferencia.infrastructure.web;

import br.com.lab.banco.transferencia.application.ChaveDuplicadaException;
import br.com.lab.banco.transferencia.application.CriarTransferenciaCommand;
import br.com.lab.banco.transferencia.application.TransferenciaService;
import br.com.lab.banco.transferencia.domain.Transferencia;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/**
 * Adaptador de entrada: traduz HTTP para o caso de uso e de volta.
 */
@RestController
public class TransferenciaController {

    private final TransferenciaService service;

    public TransferenciaController(TransferenciaService service) {
        this.service = service;
    }

    @PostMapping("/transferencias")
    public ResponseEntity<Transferencia> criar(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody TransferenciaRequest req) {

        var cmd = new CriarTransferenciaCommand(
                idempotencyKey, req.contaOrigem(), req.contaDestino(), req.valor());
        try {
            return ResponseEntity.status(HttpStatus.CREATED).body(service.criar(cmd));
        } catch (ChaveDuplicadaException e) {
            // Requisições simultâneas com a mesma chave: a UNIQUE do banco barrou a segunda.
            // A transação dela já foi revertida; devolvemos o resultado da primeira.
            return ResponseEntity.ok(service.buscarPorChave(idempotencyKey).orElseThrow());
        }
    }
}