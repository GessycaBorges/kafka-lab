package br.com.lab.banco.evento;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Evento publicado quando uma transferência é concluída.
 *
 * @param eventId identificador único da entrega do evento
 * @param transferenciaId identificador da transferência associada
 * @param contaOrigem conta que realizou o débito
 * @param contaDestino conta que recebeu o crédito
 * @param valor valor movimentado
 * @param ocorridoEm instante da conclusão da transferência
 */
public record TransferenciaConcluida(
        UUID eventId,
        UUID transferenciaId,
        String contaOrigem,
        String contaDestino,
        BigDecimal valor,
        Instant ocorridoEm) {
}
