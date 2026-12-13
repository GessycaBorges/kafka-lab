package br.com.lab.banco.transferencia.application;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.lab.banco.outbox.application.OutboxRepository;
import br.com.lab.banco.outbox.domain.EventoOutbox;
import br.com.lab.banco.transferencia.domain.Transferencia;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Testa o caso de uso com fakes em memória das portas: roda em milissegundos, sem Docker.
 */
class TransferenciaServiceTest {

    static class FakeTransferencias implements TransferenciaRepository {
        final Map<String, Transferencia> porChave = new HashMap<>();

        public Optional<Transferencia> buscarPorChave(String chave) {
            return Optional.ofNullable(porChave.get(chave));
        }

        public void salvar(String chave, Transferencia t) {
            porChave.put(chave, t);
        }
    }

    static class FakeOutbox implements OutboxRepository {
        final List<UUID> registrados = new ArrayList<>();

        public void registrar(UUID eventId, String aggregateId, String tipo, Object evento) {
            registrados.add(eventId);
        }

        public List<EventoOutbox> buscarPendentes(int limite) {
            return List.of();
        }

        public void marcarPublicado(UUID eventId) {
        }
    }

    private final FakeTransferencias transferencias = new FakeTransferencias();
    private final FakeOutbox outbox = new FakeOutbox();
    private final TransferenciaService service = new TransferenciaService(transferencias, outbox);

    private CriarTransferenciaCommand cmd(String chave) {
        return new CriarTransferenciaCommand(chave, "CONTA-A", "CONTA-B", new BigDecimal("100.00"));
    }

    @Test
    void criaTransferenciaERegistraUmEventoNoOutbox() {
        var t = service.criar(cmd("k1"));

        assertThat(transferencias.porChave).containsKey("k1");
        assertThat(outbox.registrados).hasSize(1);
        assertThat(t.contaOrigem()).isEqualTo("CONTA-A");
    }

    @Test
    void mesmaChaveDeIdempotenciaNaoDuplicaNada() {
        var primeira = service.criar(cmd("k1"));
        var segunda = service.criar(cmd("k1"));

        assertThat(segunda.id()).isEqualTo(primeira.id());
        assertThat(transferencias.porChave).hasSize(1);
        assertThat(outbox.registrados).hasSize(1);
    }
}