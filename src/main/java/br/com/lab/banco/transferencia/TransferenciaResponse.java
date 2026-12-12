package br.com.lab.banco.transferencia;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Representação da transferência devolvida pela API.
 *
 * @param id identificador único da transferência
 * @param contaOrigem identificador da conta de origem
 * @param contaDestino identificador da conta de destino
 * @param valor valor transferido
 */
public record TransferenciaResponse(UUID id, String contaOrigem, String contaDestino, BigDecimal valor) {
}
