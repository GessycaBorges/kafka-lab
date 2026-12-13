package br.com.lab.banco.transferencia.domain;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TransferenciaTest {

    @Test
    void rejeitaValorZeroOuNegativo() {
        assertThatThrownBy(() -> new Transferencia(UUID.randomUUID(), "A", "B", BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Transferencia(UUID.randomUUID(), "A", "B", new BigDecimal("-1")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejeitaTransferenciaParaMesmaConta() {
        assertThatThrownBy(() -> new Transferencia(UUID.randomUUID(), "A", "A", BigDecimal.TEN))
                .isInstanceOf(IllegalArgumentException.class);
    }
}