package br.com.lab.banco.transferencia.application;

import java.math.BigDecimal;

/**
 * Entrada do caso de uso. Não é o DTO do REST, para que a aplicação não dependa da camada web.
 */
public record CriarTransferenciaCommand(
        String idempotencyKey,
        String contaOrigem,
        String contaDestino,
        BigDecimal valor) {
}