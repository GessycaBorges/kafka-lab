package br.com.lab.banco.outbox.application;

/**
 * Indica que ocorreu uma falha ao publicar um evento da outbox.
 *
 * <p>A exceção original é preservada como causa para facilitar o diagnóstico
 * do erro de publicação.</p>
 */
public class PublicacaoException extends RuntimeException {

    /**
     * Cria uma exceção para uma falha na publicação de um evento.
     *
     * @param causa erro original que impediu a publicação
     */
    public PublicacaoException(Throwable causa) {
        super("Falha ao publicar evento", causa);
    }
}