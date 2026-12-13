package br.com.lab.banco.extrato.infrastructure.kafka;

import br.com.lab.banco.config.KafkaConfig;
import br.com.lab.banco.evento.TransferenciaConcluida;
import br.com.lab.banco.extrato.application.ExtratoService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Adaptador de entrada: consome o tópico de transferências concluídas e delega ao caso de uso.
 *
 * <p>JSON inválido lança exceção e ativa a política de retries e DLT configurada em
 * {@link br.com.lab.banco.config.KafkaConfig}.</p>
 */
@Component
public class ExtratoConsumer {

    private final ExtratoService service;
    private final ObjectMapper mapper;

    public ExtratoConsumer(ExtratoService service, ObjectMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    /**
     * @param payload evento serializado em JSON
     * @throws JsonProcessingException se o payload não puder ser convertido
     */
    @KafkaListener(topics = KafkaConfig.TOPICO)
    public void consumir(String payload) throws JsonProcessingException {
        service.processar(mapper.readValue(payload, TransferenciaConcluida.class));
    }
}