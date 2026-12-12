package br.com.lab.banco.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

/**
 * Configuração central da integração da aplicação com o Apache Kafka.
 *
 * <p>Define o tópico usado para publicar transferências concluídas, seu tópico
 * Dead Letter Topic (DLT) e a política de tratamento de falhas no consumo das
 * mensagens.</p>
 */
@Configuration
public class KafkaConfig {

    /**
     * Nome do tópico principal de transferências concluídas.
     */
    public static final String TOPICO = "transferencia-concluida";

    /**
     * Cria o tópico principal com três partições e uma réplica.
     *
     * <p>As três partições permitem processamento paralelo. A chave usada pelo
     * produtor determina a partição e preserva a ordem das mensagens da mesma
     * conta.</p>
     *
     * @return definição do tópico principal
     */
    @Bean
    NewTopic topico() {
        return TopicBuilder.name(TOPICO).partitions(3).replicas(1).build();
    }

    /**
     * Cria o Dead Letter Topic das transferências concluídas.
     *
     * <p>Mensagens que não puderem ser processadas após todas as tentativas são
     * encaminhadas automaticamente para {@code transferencia-concluida.DLT},
     * permitindo diagnóstico sem bloquear o processamento das próximas
     * mensagens.</p>
     *
     * @return definição do tópico de mensagens não processáveis
     */
    @Bean
    NewTopic topicoDlt() {
        return TopicBuilder.name(TOPICO + ".DLT").partitions(3).replicas(1).build();
    }

    /**
     * Configura retries e o encaminhamento de mensagens para a DLT.
     *
     * <p>Depois da falha inicial, a aplicação realiza três novas tentativas com
     * intervalo fixo de um segundo entre elas. Se todas falharem,
     * {@link DeadLetterPublishingRecoverer} publica a mensagem no tópico DLT
     * correspondente.</p>
     *
     * @param template template usado para publicar mensagens na DLT
     * @return manipulador de erros usado pelo consumidor Kafka
     */
    @Bean
    DefaultErrorHandler errorHandler(KafkaTemplate<String, String> template) {
        var recoverer = new DeadLetterPublishingRecoverer(template);
        return new DefaultErrorHandler(recoverer, new FixedBackOff(1000L, 3L));
    }
}
