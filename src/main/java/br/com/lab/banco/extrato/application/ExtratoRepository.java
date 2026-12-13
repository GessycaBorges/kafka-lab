package br.com.lab.banco.extrato.application;

import br.com.lab.banco.extrato.domain.EntradaExtrato;
import br.com.lab.banco.extrato.domain.TipoEntrada;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Porta de saída para registrar e consultar o extrato.
 */
public interface ExtratoRepository {

    /**
     * Registra o evento como processado.
     *
     * @return {@code true} se o evento é novo; {@code false} se já havia sido processado
     */
    boolean registrarEventoProcessado(UUID eventId);

    void adicionarEntrada(UUID eventId, String conta, TipoEntrada tipo, BigDecimal valor);

    List<EntradaExtrato> consultar(String conta);
}