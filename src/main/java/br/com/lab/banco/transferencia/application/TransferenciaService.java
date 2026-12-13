package br.com.lab.banco.transferencia.application;

import br.com.lab.banco.evento.TransferenciaConcluida;
import br.com.lab.banco.outbox.application.OutboxRepository;
import br.com.lab.banco.transferencia.domain.Transferencia;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Caso de uso de criação de transferências. Orquestra o domínio e as portas e é dono da
 * transação: a transferência e o evento do outbox são gravados juntos ou nenhum dos dois.
 */
@Service
public class TransferenciaService {

    private final TransferenciaRepository transferencias;
    private final OutboxRepository outbox;

    public TransferenciaService(TransferenciaRepository transferencias, OutboxRepository outbox) {
        this.transferencias = transferencias;
        this.outbox = outbox;
    }

    /**
     * Cria a transferência e registra o evento no outbox na mesma transação. Se a chave de
     * idempotência já existir, devolve a transferência original sem criar nada.
     */
    @Transactional
    public Transferencia criar(CriarTransferenciaCommand cmd) {
        var existente = transferencias.buscarPorChave(cmd.idempotencyKey());
        if (existente.isPresent()) {
            return existente.get();
        }

        var transferencia = new Transferencia(
                UUID.randomUUID(), cmd.contaOrigem(), cmd.contaDestino(), cmd.valor());
        transferencias.salvar(cmd.idempotencyKey(), transferencia);

        var evento = new TransferenciaConcluida(
                UUID.randomUUID(), transferencia.id(),
                transferencia.contaOrigem(), transferencia.contaDestino(),
                transferencia.valor(), Instant.now());
        outbox.registrar(evento.eventId(), transferencia.contaOrigem(), "TransferenciaConcluida", evento);

        return transferencia;
    }

    @Transactional(readOnly = true)
    public Optional<Transferencia> buscarPorChave(String idempotencyKey) {
        return transferencias.buscarPorChave(idempotencyKey);
    }
}