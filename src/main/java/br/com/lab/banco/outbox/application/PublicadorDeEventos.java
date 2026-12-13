package br.com.lab.banco.outbox.application;

/**
 * Porta de saída para publicar eventos. Quem publica (Kafka, RabbitMQ, Event Hubs)
 * é detalhe do adaptador.
 */
public interface PublicadorDeEventos {

    /** @throws PublicacaoException se o broker não confirmar o recebimento */
    void publicar(String chave, String payload);
}