package br.com.lab.banco.outbox.application;

import br.com.lab.banco.outbox.domain.EventoOutbox;
import java.util.List;
import java.util.UUID;

/**
 * Porta de saída para armazenar e consultar eventos do outbox.
 */
public interface OutboxRepository {

    /** Deve ser chamado dentro da transação do caso de uso que gerou o evento. */
    void registrar(UUID eventId, String aggregateId, String tipo, Object evento);

    /** Retorna os eventos ainda não publicados, do mais antigo para o mais novo. */
    List<EventoOutbox> buscarPendentes(int limite);

    void marcarPublicado(UUID eventId);
}