package com.presupuestos.presupuestos.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(PresupuestoDuplicadoException.class)
    public ResponseEntity<Map<String, Object>> manejarDuplicado(PresupuestoDuplicadoException ex) {
        return construirRespuesta(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(PresupuestoNoEncontradoException.class)
    public ResponseEntity<Map<String, Object>> manejarNoEncontrado(PresupuestoNoEncontradoException ex) {
        return construirRespuesta(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(AccesoDenegadoException.class)
    public ResponseEntity<Map<String, Object>> manejarAccesoDenegado(AccesoDenegadoException ex) {
        return construirRespuesta(HttpStatus.FORBIDDEN, ex.getMessage());
    }

    @ExceptionHandler(DatosPresupuestoInvalidosException.class)
    public ResponseEntity<Map<String, Object>> manejarDatosInvalidos(DatosPresupuestoInvalidosException ex) {
        return construirRespuesta(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(MetaNoEncontradaException.class)
    public ResponseEntity<Map<String, Object>> manejarMetaNoEncontrada(MetaNoEncontradaException ex) {
        return construirRespuesta(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(MetaDuplicadaException.class)
    public ResponseEntity<Map<String, Object>> manejarMetaDuplicada(MetaDuplicadaException ex) {
        return construirRespuesta(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(NombreEnConflictoException.class)
    public ResponseEntity<Map<String, Object>> manejarNombreEnConflicto(NombreEnConflictoException ex) {
        return construirRespuesta(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(DatosMetaInvalidaException.class)
    public ResponseEntity<Map<String, Object>> manejarDatosMetaInvalida(DatosMetaInvalidaException ex) {
        return construirRespuesta(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(SaldoNoDisponibleException.class)
    public ResponseEntity<Map<String, Object>> manejarSaldoNoDisponible(SaldoNoDisponibleException ex) {
        return construirRespuesta(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage());
    }

    @ExceptionHandler(SaldoInsuficienteException.class)
    public ResponseEntity<Map<String, Object>> manejarSaldoInsuficiente(SaldoInsuficienteException ex) {
        return construirRespuesta(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(MetaConSaldoException.class)
    public ResponseEntity<Map<String, Object>> manejarMetaConSaldo(MetaConSaldoException ex) {
        return construirRespuesta(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(RetiroFallidoException.class)
    public ResponseEntity<Map<String, Object>> manejarRetiroFallido(RetiroFallidoException ex) {
        return construirRespuesta(HttpStatus.BAD_GATEWAY, ex.getMessage());
    }

    /**
     * Violacion de una restriccion de integridad a nivel de base de datos (p.ej. el indice
     * unico funcional sobre lower(nombre) en metas_ahorro) que no fue atrapada por el
     * chequeo previo en el service: la red de seguridad para la carrera entre dos
     * requests simultaneos con el mismo nombre.
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> manejarIntegridad(DataIntegrityViolationException ex) {
        log.warn("Violacion de integridad de datos: {}", ex.getMessage());
        return construirRespuesta(HttpStatus.CONFLICT, "El recurso ya existe o viola una restriccion de unicidad");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> manejarValidacion(MethodArgumentNotValidException ex) {
        Map<String, String> errores = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(error ->
                errores.put(error.getField(), error.getDefaultMessage())
        );

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now());
        body.put("status", HttpStatus.BAD_REQUEST.value());
        body.put("error", "Datos invalidos");
        body.put("detalles", errores);
        return ResponseEntity.badRequest().body(body);
    }

    /**
     * Manejador de ultimo recurso: cualquier excepcion no capturada por los handlers de arriba
     * (Spring solo lo usa cuando ningun handler mas especifico aplica). Sin esto, la excepcion
     * caia al resolver default de Spring MVC, que dispara un forward interno a /error; en ese
     * segundo paso por la cadena de filtros JwtAuthenticationFilter (OncePerRequestFilter) no
     * se re-ejecuta, /error queda sin autenticar, y anyRequest().authenticated() devolvia 401
     * en vez del error real. Se loguea la excepcion completa (nivel ERROR) para diagnostico en
     * produccion, pero al cliente se le devuelve un mensaje generico (no se filtran detalles
     * internos).
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> manejarError(Exception ex) {
        log.error("Error no controlado", ex);
        return construirRespuesta(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno del servidor");
    }

    private ResponseEntity<Map<String, Object>> construirRespuesta(HttpStatus status, String mensaje) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now());
        body.put("status", status.value());
        body.put("error", mensaje);
        return ResponseEntity.status(status).body(body);
    }
}
