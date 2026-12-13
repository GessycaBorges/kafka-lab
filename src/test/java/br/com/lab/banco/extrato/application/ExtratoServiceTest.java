package br.com.lab.banco.extrato.application;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.lab.banco.evento.TransferenciaConcluida;
import br.com.lab.banco.extrato.domain.EntradaExtrato;
import br.com.lab.banco.extrato.domain.TipoEntrada;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ExtratoServiceTest {

    static class FakeExtrato implements ExtratoRepository {
        final Set<UUID> processados = new HashSet<>();
        final List<String> entradas = new ArrayList<>();

        public boolean registrarEventoProcessado(UUID eventId) {
            return processados.add(eventId);   // false se já existia, como o "on conflict do nothing"
        }

        public void adicionarEntrada(UUID eventId, String conta, TipoEntrada tipo, BigDecimal valor) {
            entradas.add(conta + ":" + tipo);
        }

        public List<EntradaExtrato> consultar(String conta) {
            return List.of();
        }
    }

    private final FakeExtrato repo = new FakeExtrato();
    private final ExtratoService service = new ExtratoService(repo);

    private TransferenciaConcluida evento() {
        return new TransferenciaConcluida(UUID.randomUUID(), UUID.randomUUID(),
                "CONTA-A", "CONTA-B", new BigDecimal("100.00"), Instant.now());
    }

    @Test
    void geraDebitoNaOrigemECreditoNoDestino() {
        service.processar(evento());

        assertThat(repo.entradas).containsExactly("CONTA-A:DEBITO", "CONTA-B:CREDITO");
    }

    @Test
    void eventoDuplicadoEIgnorado() {
        var ev = evento();

        service.processar(ev);
        service.processar(ev);   // o Kafka entregou duas vezes

        assertThat(repo.entradas).hasSize(2);   // nada foi duplicado
    }
}