package br.com.lab.banco.outbox.domain;

import java.util.UUID;

/**
 * Evento gravado no outbox e ainda pendente de publicação.
 *
 * @param id identificador do evento
 * @param aggregateId chave de particionamento (conta de origem)
 * @param payload evento serializado em JSON
 */
public record EventoOutbox(UUID id, String aggregateId, String payload) {
}