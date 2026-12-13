package br.com.lab.banco.outbox.infrastructure;

import br.com.lab.banco.config.KafkaConfig;
import br.com.lab.banco.outbox.application.PublicacaoException;
import br.com.lab.banco.outbox.application.PublicadorDeEventos;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * Adaptador de saída: publica eventos no Kafka.
 */
@Component
class KafkaPublicadorDeEventos implements PublicadorDeEventos {

    private final KafkaTemplate<String, String> kafka;

    KafkaPublicadorDeEventos(KafkaTemplate<String, String> kafka) {
        this.kafka = kafka;
    }

    @Override
    public void publicar(String chave, String payload) {
        try {
            // chave = id da conta: mesma conta, mesma partição, ordem preservada.
            // O get() espera a confirmação do broker antes de seguir.
            kafka.send(KafkaConfig.TOPICO, chave, payload).get(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new PublicacaoException(e);
        } catch (ExecutionException | TimeoutException e) {
            throw new PublicacaoException(e);
        }
    }
}