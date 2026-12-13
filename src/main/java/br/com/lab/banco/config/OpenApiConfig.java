package br.com.lab.banco.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.context.annotation.Configuration;

/**
 * Configura os metadados da especificação OpenAPI da aplicação.
 *
 * <p>Define o título, a versão e a descrição exibidos na documentação Swagger
 * da API do Lab Kafka.</p>
 */
@Configuration
@OpenAPIDefinition(info = @Info(
        title = "API do Lab Kafka",
        version = "v1",
        description = "API para criação de transferências e consulta de extratos."))
public class OpenApiConfig {
}
