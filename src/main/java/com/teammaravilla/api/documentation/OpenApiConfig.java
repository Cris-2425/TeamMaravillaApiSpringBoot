package com.teammaravilla.api.documentation;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(name = "springdoc.api-docs.enabled", havingValue = "true")
public class OpenApiConfig {
    @Bean
    OpenAPI teamMaravillaOpenApi() {
        return new OpenAPI()
                .info(new Info().title("TeamMaravilla API").version("1")
                        .description("API de TeamMaravillaApp. Registro y login públicos; el resto requiere "
                                + "Bearer JWT. user.id es un UUID, no un token. Sin refresh tokens. "
                                + "Las listas ajenas se responden como inexistentes (404)."))
                .components(new Components()
                        .addSecuritySchemes("bearerAuth", new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT"))
                        .addSchemas("ApiProblem", new ObjectSchema()
                                .addProperty("type", new StringSchema().example("about:blank"))
                                .addProperty("title", new StringSchema().example("Unauthorized"))
                                .addProperty("status", new IntegerSchema().example(401))
                                .addProperty("detail", new StringSchema())
                                .addProperty("instance", new StringSchema())));
    }

    @Bean
    OperationCustomizer problemResponses() {
        return (operation, handler) -> {
            // Even public endpoints reject a supplied malformed Authorization header.
            operation.getResponses().addApiResponse("401", new ApiResponse()
                    .description("Autenticación requerida, credenciales incorrectas o token inválido"));
            operation.getResponses().forEach((code, response) -> {
                if (code.matches("4[0-9]{2}")) {
                    response.setContent(new Content().addMediaType("application/problem+json",
                            new MediaType().schema(new Schema<>().$ref("#/components/schemas/ApiProblem"))));
                }
            });
            return operation;
        };
    }
}
