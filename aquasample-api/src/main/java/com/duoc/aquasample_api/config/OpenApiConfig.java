package com.duoc.aquasample_api.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Swagger UI (/swagger-ui.html). El botón Authorize recibe el token de
 * POST /api/auth/login y Swagger lo envía en cada petición.
 */
@Configuration
public class OpenApiConfig {

    private static final String ESQUEMA = "token";

    @Bean
    public OpenAPI aquaSampleOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("AquaSample API")
                        .version("1.0")
                        .description("Backend de AquaSample (ALDEMAR SpA): registro, conteo y trazabilidad de muestras de choritos. "
                                + "Primero POST /api/auth/login y luego Authorize con el token."))
                .components(new Components().addSecuritySchemes(ESQUEMA,
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer")))
                .addSecurityItem(new SecurityRequirement().addList(ESQUEMA));
    }
}
