package com.presupuestos.usuarios.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;

/**
 * Configuracion global de OpenAPI (springdoc). No afecta la logica de negocio:
 * solo describe la API para /v3/api-docs y la Swagger UI en /swagger-ui.html.
 */
@OpenAPIDefinition(
        info = @Info(
                title = "Usuarios Service API",
                version = "v1",
                description = "Microservicio de usuarios: registro, login y autenticacion via JWT."
        )
)
@SecurityScheme(
        name = "bearerAuth",
        type = io.swagger.v3.oas.annotations.enums.SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        in = SecuritySchemeIn.HEADER,
        description = "JWT obtenido en POST /api/auth/login. Enviar como: Authorization: Bearer <token>"
)
public class OpenApiConfig {
}
