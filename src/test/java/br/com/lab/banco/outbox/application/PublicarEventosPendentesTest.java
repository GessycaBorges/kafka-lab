package br.com.lab.banco.outbox.application;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.lab.banco.outbox.domain.EventoOutbox;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PublicarEventosPendentesTest {

    static class FakeOutbox implements OutboxRepository {
        final List<EventoOutbox> pendentes;
        final List<UUID> publicados = new ArrayList<>();

        FakeOutbox(List<EventoOutbox> pendentes) {
            this.pendentes = pendentes;
        }

        public void registrar(UUID eventId, String aggregateId, String tipo, Object evento) {
        }

        public List<EventoOutbox> buscarPendentes(int limite) {
            return pendentes;
        }

        public void marcarPublicado(UUID eventId) {
            publicados.add(eventId);
        }
    }

    private final EventoOutbox e1 = new EventoOutbox(UUID.randomUUID(), "A", "{}");
    private final EventoOutbox e2 = new EventoOutbox(UUID.randomUUID(), "A", "{}");

    @Test
    void publicaEMarcaTodosQuandoOBrokerEstaDisponivel() {
        var outbox = new FakeOutbox(List.of(e1, e2));

        new PublicarEventosPendentes(outbox, (chave, payload) -> { }).executar();

        assertThat(outbox.publicados).containsExactly(e1.id(), e2.id());
    }

    @Test
    void seOBrokerFalharNaoMarcaComoPublicadoEPreservaAOrdem() {
        var outbox = new FakeOutbox(List.of(e1, e2));
        var tentativas = new ArrayList<String>();
        PublicadorDeEventos fora = (chave, payload) -> {
            tentativas.add(chave);
            throw new PublicacaoException(new RuntimeException("broker fora"));
        };

        new PublicarEventosPendentes(outbox, fora).executar();

        assertThat(outbox.publicados).isEmpty();   // nada marcado: continua pendente
        assertThat(tentativas).hasSize(1);         // parou no primeiro erro, não furou a ordem
    }
}