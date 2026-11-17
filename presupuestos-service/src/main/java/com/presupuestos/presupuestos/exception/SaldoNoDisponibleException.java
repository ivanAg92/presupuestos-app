package com.presupuestos.presupuestos.exception;

/**
 * El saldo acumulado de una meta no se pudo calcular (transacciones-service no respondio).
 * Se usa tanto para retiros como para eliminar: en ningun caso se procede "a ciegas"
 * asumiendo un valor -- se rechaza con 503.
 */
public class SaldoNoDisponibleException extends RuntimeException {

    public SaldoNoDisponibleException(String mensaje) {
        super(mensaje);
    }
}
