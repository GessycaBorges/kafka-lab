package br.com.lab.banco.outbox.infrastructure;

import br.com.lab.banco.outbox.application.PublicarEventosPendentes;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Adaptador de entrada: aciona a publicação dos eventos pendentes a cada segundo.
 */
@Component
class OutboxScheduler {

    private final PublicarEventosPendentes publicarEventosPendentes;

    OutboxScheduler(PublicarEventosPendentes publicarEventosPendentes) {
        this.publicarEventosPendentes = publicarEventosPendentes;
    }

    @Scheduled(fixedDelay = 1000)
    void rodar() {
        publicarEventosPendentes.executar();
    }
}