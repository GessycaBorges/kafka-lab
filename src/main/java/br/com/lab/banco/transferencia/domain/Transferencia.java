package br.com.lab.banco.transferencia.domain;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Transferência entre duas contas. Java puro, sem Spring, banco ou Kafka.
 * As regras de negócio valem em qualquer lugar onde o objeto for criado.
 *
 * @param id identificador único da transferência
 * @param contaOrigem identificador da conta de origem
 * @param contaDestino identificador da conta de destino; deve ser diferente da origem
 * @param valor valor transferido; deve ser positivo
 */
public record Transferencia(UUID id, String contaOrigem, String contaDestino, BigDecimal valor) {

    public Transferencia {
        if (valor == null || valor.signum() <= 0) {
            throw new IllegalArgumentException("O valor deve ser positivo");
        }
        if (contaOrigem.equals(contaDestino)) {
            throw new IllegalArgumentException("Conta de origem e destino devem ser diferentes");
        }
    }
}