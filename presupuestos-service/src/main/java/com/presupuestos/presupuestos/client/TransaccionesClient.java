package com.presupuestos.presupuestos.client;

import com.presupuestos.presupuestos.exception.RetiroFallidoException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.net.SocketTimeoutException;
import java.time.Duration;
import java.time.LocalDate;

/**
 * Cliente HTTP hacia transacciones-service. Sin autenticacion servicio-a-servicio propia:
 * reenvia tal cual el header Authorization (el mismo JWT) que llego en la peticion original
 * del usuario, para que transacciones-service lo valide exactamente igual que si el usuario
 * le hubiera pegado directo.
 *
 * Sin Circuit Breaker todavia (solo timeouts de 2s connect / 2s read). Los metodos de
 * LECTURA (obtenerTotalGastado*, obtenerAcumulado) nunca lanzan: cualquier fallo se loguea
 * como WARN y se traduce en null, para no tumbar la peticion del usuario (el llamador
 * decide que hacer con un resultado "no disponible").
 *
 * crearGastoDeRetiro es la UNICA llamada de ESCRITURA: ahi un fallo si importa (el retiro
 * del usuario puede no haberse aplicado), por eso loguea en ERROR y LANZA en vez de
 * devolver null -- ver su propio Javadoc y RetiroFallidoException.
 */
@Component
public class TransaccionesClient {

    private static final Logger log = LoggerFactory.getLogger(TransaccionesClient.class);

    private static final String PATH_TOTAL_GASTADO =
            "/api/transacciones/total-gastado?categoria={categoria}&mes={mes}&anio={anio}";
    private static final String PATH_TOTAL_GASTADO_POR_RANGO =
            "/api/transacciones/total-gastado?categoria={categoria}&fechaInicio={fechaInicio}&fechaFin={fechaFin}";
    private static final String PATH_TOTAL_POR_CATEGORIA =
            "/api/transacciones/total-por-categoria?categoria={categoria}&tipo={tipo}";
    private static final String PATH_CREAR_TRANSACCION = "/api/transacciones";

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

    /**
     * Acumulado de una meta de ahorro = INGRESOS - GASTOS de la categoria (nombre de la
     * meta), nunca filtrado por periodo (una meta acumula siempre). Requiere DOS llamadas
     * (una por tipo); si la primera ya fallo, ni siquiera intenta la segunda. Nunca lanza.
     */
    public BigDecimal obtenerAcumulado(String categoria, String authorizationHeader) {
        BigDecimal ingresos = obtenerTotalPorCategoriaYTipo(categoria, "INGRESO", authorizationHeader);
        if (ingresos == null) {
            return null;
        }

        BigDecimal gastos = obtenerTotalPorCategoriaYTipo(categoria, "GASTO", authorizationHeader);
        if (gastos == null) {
            return null;
        }

        return ingresos.subtract(gastos);
    }

    private BigDecimal obtenerTotalPorCategoriaYTipo(String categoria, String tipo, String authorizationHeader) {
        String url = transaccionesServiceUrl + PATH_TOTAL_POR_CATEGORIA;

        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.AUTHORIZATION, authorizationHeader);
        HttpEntity<Void> requestEntity = new HttpEntity<>(headers);

        try {
            TotalPorCategoriaResponse response = restTemplate.exchange(
                    url, HttpMethod.GET, requestEntity, TotalPorCategoriaResponse.class, categoria, tipo
            ).getBody();

            if (response == null) {
                log.warn("transacciones-service devolvio un body vacio en {}", url);
                return null;
            }
            return response.getTotal();
        } catch (Exception ex) {
            log.warn(
                    "No se pudo obtener el total por categoria desde transacciones-service "
                            + "(categoria={}, tipo={}): {}: {}",
                    categoria, tipo, ex.getClass().getSimpleName(), ex.getMessage()
            );
            return null;
        }
    }

    /**
     * Crea un GASTO en transacciones-service para un retiro de una meta de ahorro. A
     * diferencia de los demas metodos de esta clase, ESTE es un llamado de ESCRITURA:
     * nunca devuelve null, siempre loguea en ERROR y LANZA RetiroFallidoException si falla,
     * distinguiendo si el retiro con certeza no se aplico (no se pudo conectar) o si el
     * resultado es incierto (timeout de lectura: el request si se mando, pudo haberse
     * procesado igual y solo se perdio la respuesta).
     */
    public void crearGastoDeRetiro(String categoria, BigDecimal monto, String descripcion, String authorizationHeader) {
        String url = transaccionesServiceUrl + PATH_CREAR_TRANSACCION;

        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.AUTHORIZATION, authorizationHeader);
        headers.setContentType(MediaType.APPLICATION_JSON);

        CrearTransaccionRequest body = new CrearTransaccionRequest(
                categoria, "GASTO", monto, descripcion, LocalDate.now()
        );
        HttpEntity<CrearTransaccionRequest> requestEntity = new HttpEntity<>(body, headers);

        try {
            restTemplate.exchange(url, HttpMethod.POST, requestEntity, Void.class);
        } catch (ResourceAccessException ex) {
            if (esTimeoutDeLectura(ex)) {
                log.error(
                        "Timeout de LECTURA creando el GASTO de retiro en transacciones-service "
                                + "(categoria={}, monto={}): resultado incierto, el GASTO pudo haberse creado igual: {}",
                        categoria, monto, ex.getMessage()
                );
                throw RetiroFallidoException.resultadoIncierto();
            }
            log.error(
                    "No se pudo conectar con transacciones-service para crear el GASTO de retiro "
                            + "(categoria={}, monto={}): el retiro no se realizo: {}",
                    categoria, monto, ex.getMessage()
            );
            throw RetiroFallidoException.noRealizado();
        } catch (Exception ex) {
            log.error(
                    "transacciones-service rechazo la creacion del GASTO de retiro "
                            + "(categoria={}, monto={}): {}: {}",
                    categoria, monto, ex.getClass().getSimpleName(), ex.getMessage()
            );
            throw RetiroFallidoException.noRealizado();
        }
    }

    /**
     * SimpleClientHttpRequestFactory (HttpURLConnection por debajo) lanza SocketTimeoutException
     * tanto para timeout de conexion como de lectura; la unica forma de distinguirlos es el
     * mensaje ("connect timed out" vs "Read timed out").
     */
    private boolean esTimeoutDeLectura(ResourceAccessException ex) {
        Throwable causa = ex.getCause();
        return causa instanceof SocketTimeoutException
                && causa.getMessage() != null
                && causa.getMessage().toLowerCase().contains("read");
    }
}
