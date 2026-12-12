package br.com.lab.banco;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Ponto de entrada da aplicação Spring Boot.
 *
 * <p>Inicializa o contexto da aplicação, habilita a execução das tarefas
 * agendadas do relay do outbox e registra os componentes REST e Kafka.</p>
 */
@SpringBootApplication
@EnableScheduling
public class LabApplication {
    /**
     * Inicia a aplicação.
     *
     * @param args argumentos recebidos pela linha de comando
     */
    public static void main(String[] args) {
        SpringApplication.run(LabApplication.class, args);
    }
}
