package br.com.lab.banco.transferencia;

import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "Transferências", description = "Criação idempotente de transferências")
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
    @Operation(summary = "Criar transferência", description = "Cria uma transferência e registra o evento na outbox."
            + " Requisições repetidas com a mesma chave de idempotência retornam a transferência existente.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Transferência criada",
                    content = @Content(schema = @Schema(implementation = TransferenciaResponse.class))),
            @ApiResponse(responseCode = "200", description = "Transferência já existente para a chave informada",
                    content = @Content(schema = @Schema(implementation = TransferenciaResponse.class))),
            @ApiResponse(responseCode = "400", description = "Cabeçalho ausente ou corpo inválido")
    })
    public ResponseEntity<TransferenciaResponse> criar(
            @Parameter(description = "Chave única da operação para garantir idempotência", example = "abc-1")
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
