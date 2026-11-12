package com.presupuestos.presupuestos.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;

/**
 * Configuracion global de OpenAPI (springdoc). No afecta la logica de negocio:
 * solo describe la API para /v3/api-docs y la Swagger UI en /swagger-ui.html.
 */
@OpenAPIDefinition(
        info = @Info(
                title = "Presupuestos Service API",
                version = "v1",
                description = "Microservicio de presupuestos por categoria, mes y anio, ligados al usuario "
                        + "autenticado. Valida JWT emitidos por usuarios-service localmente (mismo secreto compartido)."
        )
)
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        in = SecuritySchemeIn.HEADER,
        description = "JWT emitido por POST /api/auth/login en usuarios-service. Enviar como: Authorization: Bearer <token>"
)
public class OpenApiConfig {
}
