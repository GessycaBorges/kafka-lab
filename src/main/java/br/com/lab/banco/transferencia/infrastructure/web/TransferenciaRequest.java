package br.com.lab.banco.transferencia.infrastructure.web;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * Dados enviados pelo cliente para solicitar uma transferência.
 *
 * @param contaOrigem identificador da conta de origem; não pode ficar em branco
 * @param contaDestino identificador da conta de destino; não pode ficar em branco
 * @param valor valor da transferência, limitado a pelo menos R$ 0,01
 */
public record TransferenciaRequest(
        @NotBlank String contaOrigem,
        @NotBlank String contaDestino,
        @NotNull @DecimalMin("0.01") BigDecimal valor) {
}
