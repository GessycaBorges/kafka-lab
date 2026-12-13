package br.com.lab.banco.transferencia.application;

import br.com.lab.banco.transferencia.domain.Transferencia;
import java.util.Optional;

/**
 * Porta de saída para persistir transferências.
 */
public interface TransferenciaRepository {

    Optional<Transferencia> buscarPorChave(String idempotencyKey);

    /** @throws ChaveDuplicadaException se a chave de idempotência já existir */
    void salvar(String idempotencyKey, Transferencia transferencia);
}