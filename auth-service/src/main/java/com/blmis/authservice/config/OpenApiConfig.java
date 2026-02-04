package com.blmis.authservice.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI authServiceOpenAPI() {
        Server devServer = new Server()
                .url("http://localhost:8080/api/v1/auth")
                .description("API Gateway - Auth Service");

        Contact contact = new Contact()
                .name("BLMIS Support")
                .email("support@blmis.gov.bt");

        Info info = new Info()
                .title("BLMIS Auth Service API")
                .version("1.0")
                .contact(contact)
                .description("Authentication Service API for NDI login, signup, token management, and password operations.")
                .termsOfService("https://blmis.gov.bt/terms")
                .license(new License().name("Government License"));

        return new OpenAPI()
                .info(info)
                .servers(List.of(devServer));
    }
}

