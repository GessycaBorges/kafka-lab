package br.com.lab.banco.extrato.application;

import br.com.lab.banco.evento.TransferenciaConcluida;
import br.com.lab.banco.extrato.domain.EntradaExtrato;
import br.com.lab.banco.extrato.domain.TipoEntrada;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Caso de uso do extrato: atualiza os lançamentos a partir de eventos e responde consultas.
 */
@Service
public class ExtratoService {

    private static final Logger log = LoggerFactory.getLogger(ExtratoService.class);

    private final ExtratoRepository extrato;

    public ExtratoService(ExtratoRepository extrato) {
        this.extrato = extrato;
    }

    /**
     * Processa uma transferência concluída de forma idempotente. Registrar o evento e gravar
     * os lançamentos acontecem na mesma transação. Se o {@code eventId} já existe, a entrega
     * é duplicada e nada é gravado.
     */
    @Transactional
    public void processar(TransferenciaConcluida ev) {
        if (!extrato.registrarEventoProcessado(ev.eventId())) {
            log.info("Evento {} duplicado, ignorado", ev.eventId());
            return;
        }
        extrato.adicionarEntrada(ev.eventId(), ev.contaOrigem(), TipoEntrada.DEBITO, ev.valor());
        extrato.adicionarEntrada(ev.eventId(), ev.contaDestino(), TipoEntrada.CREDITO, ev.valor());
        log.info("Evento {} processado", ev.eventId());
    }

    @Transactional(readOnly = true)
    public List<EntradaExtrato> consultar(String conta) {
        return extrato.consultar(conta);
    }
}