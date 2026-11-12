package com.presupuestos.presupuestos.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;

/**
 * Cliente HTTP hacia transacciones-service. Sin autenticacion servicio-a-servicio propia:
 * reenvia tal cual el header Authorization (el mismo JWT) que llego en la peticion original
 * del usuario, para que transacciones-service lo valide exactamente igual que si el usuario
 * le hubiera pegado directo.
 *
 * Sin Circuit Breaker todavia (solo timeouts de 2s connect / 2s read). Cualquier fallo
 * (timeout, conexion rechazada, respuesta no-2xx, body inesperado) se loguea como WARN y se
 * traduce en null: nunca propaga la excepcion, para no tumbar la peticion del usuario.
 */
@Component
public class TransaccionesClient {

    private static final Logger log = LoggerFactory.getLogger(TransaccionesClient.class);

    private static final String PATH_TOTAL_GASTADO =
            "/api/transacciones/total-gastado?categoria={categoria}&mes={mes}&anio={anio}";
    private static final String PATH_TOTAL_GASTADO_POR_RANGO =
            "/api/transacciones/total-gastado?categoria={categoria}&fechaInicio={fechaInicio}&fechaFin={fechaFin}";

    private final RestTemplate restTemplate;
    private final String transaccionesServiceUrl;

    public TransaccionesClient(
            RestTemplateBuilder restTemplateBuilder,
            @Value("${transacciones.service.url}") String transaccionesServiceUrl
    ) {
        this.restTemplate = restTemplateBuilder
                .setConnectTimeout(Duration.ofSeconds(2))
                .setReadTimeout(Duration.ofSeconds(2))
                .build();
        this.transaccionesServiceUrl = transaccionesServiceUrl;
    }

    /**
     * Devuelve el total gastado para esa categoria/mes/anio, o null si la llamada fallo por
     * cualquier motivo. Nunca lanza.
     */
    public BigDecimal obtenerTotalGastado(String categoria, Integer mes, Integer anio, String authorizationHeader) {
        String url = transaccionesServiceUrl + PATH_TOTAL_GASTADO;

        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.AUTHORIZATION, authorizationHeader);
        HttpEntity<Void> requestEntity = new HttpEntity<>(headers);

        try {
            TotalGastadoResponse response = restTemplate.exchange(
                    url, HttpMethod.GET, requestEntity, TotalGastadoResponse.class, categoria, mes, anio
            ).getBody();

            if (response == null) {
                log.warn("transacciones-service devolvio un body vacio en {}", url);
                return null;
            }
            return response.getTotalGastado();
        } catch (Exception ex) {
            log.warn(
                    "No se pudo obtener el total gastado desde transacciones-service "
                            + "(categoria={}, mes={}, anio={}): {}: {}",
                    categoria, mes, anio, ex.getClass().getSimpleName(), ex.getMessage()
            );
            return null;
        }
    }

    /**
     * Igual que obtenerTotalGastado, pero para presupuestos con periodicidad no mensual
     * (QUINCENAL/PERSONALIZADO): usa el modo por rango de fechas que transacciones-service
     * acepta como alternativa a mes/anio en el mismo endpoint.
     */
    public BigDecimal obtenerTotalGastadoPorRango(
            String categoria, LocalDate fechaInicio, LocalDate fechaFin, String authorizationHeader
    ) {
        String url = transaccionesServiceUrl + PATH_TOTAL_GASTADO_POR_RANGO;

        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.AUTHORIZATION, authorizationHeader);
        HttpEntity<Void> requestEntity = new HttpEntity<>(headers);

        try {
            TotalGastadoResponse response = restTemplate.exchange(
                    url, HttpMethod.GET, requestEntity, TotalGastadoResponse.class, categoria, fechaInicio, fechaFin
            ).getBody();

            if (response == null) {
                log.warn("transacciones-service devolvio un body vacio en {}", url);
                return null;
            }
            return response.getTotalGastado();
        } catch (Exception ex) {
            log.warn(
                    "No se pudo obtener el total gastado por rango desde transacciones-service "
                            + "(categoria={}, fechaInicio={}, fechaFin={}): {}: {}",
                    categoria, fechaInicio, fechaFin, ex.getClass().getSimpleName(), ex.getMessage()
            );
            return null;
        }
    }
}
