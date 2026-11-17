package com.presupuestos.presupuestos.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.presupuestos.presupuestos.exception.RetiroFallidoException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

/**
 * Pruebas de crearGastoDeRetiro: la UNICA llamada de ESCRITURA de TransaccionesClient (todas
 * las demas son de lectura y nunca lanzan). Usa MockRestServiceServer para simular las
 * respuestas de transacciones-service sin levantar nada real.
 *
 * TransaccionesClient construye su propio RestTemplate dentro del constructor (no se puede
 * inyectar uno desde afuera), asi que cada prueba lo extrae por reflexion despues de crear el
 * cliente, y ata el servidor simulado a esa instancia (MockRestServiceServer.bindTo reemplaza
 * el ClientHttpRequestFactory del RestTemplate real por uno simulado).
 */
class TransaccionesClientTest {

    private static final String BASE_URL = "http://transacciones-service";

    private TransaccionesClient client;
    private MockRestServiceServer mockServer;

    @BeforeEach
    void prepararClienteConServidorSimulado() throws Exception {
        // RestTemplateBuilder "pelado" (sin el contexto de Spring Boot detras) no trae el
        // ObjectMapper de la aplicacion -- su Jackson por defecto serializa LocalDate como
        // array [2026,11,12], no como "2026-11-12". En produccion esto no pasa porque Spring
        // inyecta un RestTemplateBuilder ya configurado con el ObjectMapper de la app (que
        // registra JavaTimeModule y desactiva WRITE_DATES_AS_TIMESTAMPS). Lo replicamos aca
        // a mano para que la prueba refleje el comportamiento real.
        ObjectMapper objectMapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        RestTemplateBuilder builder = new RestTemplateBuilder()
                .messageConverters(new MappingJackson2HttpMessageConverter(objectMapper));

        client = new TransaccionesClient(builder, BASE_URL);

        Field campoRestTemplate = TransaccionesClient.class.getDeclaredField("restTemplate");
        campoRestTemplate.setAccessible(true);
        RestTemplate restTemplate = (RestTemplate) campoRestTemplate.get(client);

        mockServer = MockRestServiceServer.bindTo(restTemplate).build();
    }

    @Test
    void conexionRechazada_lanzaRetiroFallidoNoRealizado() {
        // Preparar: el servidor simulado responde a la unica llamada esperada lanzando una
        // IOException de conexion rechazada. RestTemplate la envuelve automaticamente en
        // ResourceAccessException (no es un SocketTimeoutException, asi que no cuenta como
        // timeout de lectura).
        mockServer.expect(requestTo(BASE_URL + "/api/transacciones"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(request -> {
                    throw new ConnectException("Connection refused");
                });

        // Ejecutar: crearGastoDeRetiro debe lanzar (nunca devuelve null, a diferencia de los
        // metodos de lectura de esta misma clase).
        RetiroFallidoException excepcion = assertThrows(
                RetiroFallidoException.class,
                () -> client.crearGastoDeRetiro("Laptop", new BigDecimal("200"), "retiro parcial", "Bearer token")
        );

        // Verificar: el mensaje debe decir que el retiro NO se realizo (certeza, no duda).
        assertTrue(excepcion.getMessage().contains("NO se realizo"));
        mockServer.verify();
    }

    @Test
    void timeoutDeLectura_lanzaRetiroFallidoResultadoIncierto() {
        // Preparar: el servidor simulado responde lanzando un timeout de LECTURA -- el
        // request SI se mando, solo se agoto el tiempo esperando la respuesta (distinto de un
        // timeout de conexion, que se detecta por el texto del mensaje: "Read timed out").
        mockServer.expect(requestTo(BASE_URL + "/api/transacciones"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(request -> {
                    throw new SocketTimeoutException("Read timed out");
                });

        // Ejecutar: debe lanzar igual, pero con el mensaje distinto.
        RetiroFallidoException excepcion = assertThrows(
                RetiroFallidoException.class,
                () -> client.crearGastoDeRetiro("Laptop", new BigDecimal("200"), "retiro parcial", "Bearer token")
        );

        // Verificar: el mensaje debe avisar que el resultado es incierto y pedir revisar el
        // saldo antes de reintentar (no se puede asumir que el retiro se aplico o no).
        assertTrue(excepcion.getMessage().contains("Revisa el saldo"));
        mockServer.verify();
    }

    @Test
    void respuestaNo2xx_lanzaRetiroFallidoNoRealizado() {
        // Preparar: transacciones-service responde 500. A diferencia de los dos casos de
        // arriba, aca el request SI llego al servidor y fue procesado (solo que fallo) --
        // RestTemplate lo traduce en HttpServerErrorException, NO en ResourceAccessException,
        // asi que cae en el catch generico de crearGastoDeRetiro.
        mockServer.expect(requestTo(BASE_URL + "/api/transacciones"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        // Ejecutar: tambien debe lanzar.
        RetiroFallidoException excepcion = assertThrows(
                RetiroFallidoException.class,
                () -> client.crearGastoDeRetiro("Laptop", new BigDecimal("200"), "retiro parcial", "Bearer token")
        );

        // Verificar: se trata igual que "no se realizo" (un 500 de un request bien formado que
        // nosotros mismos construimos es indicio suficiente de que no se aplico; no hay una
        // tercera categoria de mensaje para este caso).
        assertTrue(excepcion.getMessage().contains("NO se realizo"));
        mockServer.verify();
    }

    @Test
    void exito_creaElGastoConCategoriaTipoYMontoCorrectos() {
        // Preparar: el servidor simulado acepta el POST, verificando que el body tenga
        // exactamente categoria/tipo/monto/fecha esperados (tipo siempre "GASTO", fecha
        // siempre la de hoy) y que el header Authorization se reenvie tal cual.
        String bodyEsperado = "{"
                + "\"categoria\":\"Laptop\","
                + "\"tipo\":\"GASTO\","
                + "\"monto\":200,"
                + "\"descripcion\":\"retiro parcial\","
                + "\"fecha\":\"" + LocalDate.now() + "\""
                + "}";

        mockServer.expect(requestTo(BASE_URL + "/api/transacciones"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer token"))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().json(bodyEsperado))
                .andRespond(withStatus(HttpStatus.CREATED));

        // Ejecutar: no debe lanzar ninguna excepcion.
        assertDoesNotThrow(() ->
                client.crearGastoDeRetiro("Laptop", new BigDecimal("200"), "retiro parcial", "Bearer token")
        );

        // Verificar: el servidor simulado confirma que recibio exactamente la llamada esperada
        // (si el body no hubiera coincidido, mockServer.verify() ya habria fallado antes).
        mockServer.verify();
    }
}
