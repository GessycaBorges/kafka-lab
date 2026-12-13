package br.com.lab.banco.extrato.domain;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Lançamento do extrato de uma conta.
 *
 * @param tipo débito ou crédito
 * @param valor valor do lançamento
 * @param criadoEm instante em que o lançamento foi registrado
 */
public record EntradaExtrato(TipoEntrada tipo, BigDecimal valor, Instant criadoEm) {
}