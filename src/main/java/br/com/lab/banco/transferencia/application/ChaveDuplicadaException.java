package br.com.lab.banco.transferencia.application;

/**
 * Indica que a chave de idempotência já foi usada. O adaptador de persistência traduz
 * o erro do banco para esta exceção.
 */
public class ChaveDuplicadaException extends RuntimeException {
    public ChaveDuplicadaException(String chave) {
        super("Chave de idempotência já utilizada: " + chave);
    }
}