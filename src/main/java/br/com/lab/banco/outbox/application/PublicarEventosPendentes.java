package br.com.lab.banco.outbox.application;

import br.com.lab.banco.outbox.domain.EventoOutbox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Publica eventos pendentes do outbox. Semântica at-least-once: se a aplicação cair entre
 * publicar e marcar como publicado, o evento sai de novo. Por isso o consumidor deve ser
 * idempotente.
 */
@Service
public class PublicarEventosPendentes {

    private static final Logger log = LoggerFactory.getLogger(PublicarEventosPendentes.class);

    private final OutboxRepository outbox;
    private final PublicadorDeEventos publicador;

    public PublicarEventosPendentes(OutboxRepository outbox, PublicadorDeEventos publicador) {
        this.outbox = outbox;
        this.publicador = publicador;
    }

    public void executar() {
        for (EventoOutbox evento : outbox.buscarPendentes(100)) {
            try {
                publicador.publicar(evento.aggregateId(), evento.payload());
                outbox.marcarPublicado(evento.id());
                log.info("Evento {} publicado", evento.id());
            } catch (PublicacaoException e) {
                // Para no primeiro erro para não furar a ordem. Tenta de novo no próximo ciclo.
                log.warn("Evento {} não publicado, tentará de novo: {}", evento.id(), e.getMessage());
                return;
            }
        }
    }
}