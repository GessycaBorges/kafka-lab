package br.com.lab.banco.transferencia;

import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/**
 * Expõe o endpoint HTTP para criação de transferências.
 */
@RestController
public class TransferenciaController {

    private final TransferenciaService service;

    public TransferenciaController(TransferenciaService service) {
        this.service = service;
    }

    /**
     * Cria uma transferência ou retorna a existente para a mesma chave de
     * idempotência.
     *
     * <p>Caso duas requisições simultâneas usem a mesma chave, uma violação de
     * unicidade pode ocorrer. Nesse caso o resultado já persistido pela primeira
     * requisição é devolvido com o status HTTP 200.</p>
     *
     * @param idempotencyKey chave que identifica uma operação de forma única
     * @param req dados da transferência
     * @return transferência criada ou existente
     */
    @PostMapping("/transferencias")
    public ResponseEntity<TransferenciaResponse> criar(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody TransferenciaRequest req) {
        try {
            return ResponseEntity.status(HttpStatus.CREATED).body(service.criar(idempotencyKey, req));
        } catch (DataIntegrityViolationException e) {
            // Duas requisições simultâneas com a mesma chave: a constraint UNIQUE do banco
            // barrou a segunda. Devolvemos o resultado da primeira.
            return ResponseEntity.ok(service.buscarPorChave(idempotencyKey).orElseThrow());
        }
    }
}
