package com.example.taskmaster.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configures the OpenAPI/Swagger documentation.
 *
 * Why document the API this way instead of just the README?
 *   springdoc-openapi inspects our @RestController classes, @RequestMapping
 *   annotations, and DTOs at runtime and generates a live, browsable spec.
 *   Reviewers (or teammates) can hit /swagger-ui.html, see every endpoint,
 *   and try requests directly from the browser — no Postman collection needed.
 *
 * The SecurityScheme below adds an "Authorize" button to Swagger UI that lets
 * you paste a JWT once and have it attached to every subsequent request,
 * mirroring how the real Authorization: Bearer <token> header works.
 */
@Configuration
public class OpenApiConfig {

    private static final String BEARER_SCHEME_NAME = "bearerAuth";

    @Bean
    public OpenAPI taskMasterOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("TaskMaster API")
                        .description("Task tracking & team collaboration backend — "
                                + "authentication, tasks, teams, comments, attachments, and real-time notifications.")
                        .version("v1.0")
                        .contact(new Contact().name("Ritesh Bhardwaj")))
                // Registers "bearerAuth" as a reusable security scheme
                .components(new Components()
                        .addSecuritySchemes(BEARER_SCHEME_NAME, new SecurityScheme()
                                .name(BEARER_SCHEME_NAME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                // Applies the bearer scheme to every endpoint by default
                .addSecurityItem(new SecurityRequirement().addList(BEARER_SCHEME_NAME));
    }
}
