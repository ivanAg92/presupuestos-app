package com.presupuestos.presupuestos.exception;

/**
 * Fallo la escritura hacia transacciones-service al crear el GASTO de un retiro.
 * Distingue dos casos porque NO son equivalentes para el cliente:
 * - noRealizado(): el request nunca llego a transacciones-service (conexion rechazada
 *   o timeout de CONEXION) -- con certeza el retiro no se aplico.
 * - resultadoIncierto(): timeout de LECTURA -- el request SI se mando, solo se perdio
 *   la respuesta; transacciones-service pudo haber creado el GASTO igual. No se puede
 *   asumir ninguna de las dos cosas, por eso el mensaje pide revisar el saldo antes de
 *   reintentar (reintentar a ciegas podria duplicar el retiro).
 */
public class RetiroFallidoException extends RuntimeException {

    private RetiroFallidoException(String mensaje) {
        super(mensaje);
    }

    public static RetiroFallidoException noRealizado() {
        return new RetiroFallidoException(
                "No se pudo registrar el retiro en transacciones-service; el retiro NO se realizo. "
                        + "Intenta de nuevo."
        );
    }

    public static RetiroFallidoException resultadoIncierto() {
        return new RetiroFallidoException(
                "No se pudo confirmar si el retiro se registro (se agoto el tiempo de espera "
                        + "esperando la respuesta). Revisa el saldo actual de la meta antes de "
                        + "reintentar, para evitar un retiro duplicado."
        );
    }
}
