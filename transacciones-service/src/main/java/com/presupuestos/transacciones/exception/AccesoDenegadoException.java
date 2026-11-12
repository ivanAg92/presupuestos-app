package com.presupuestos.transacciones.exception;

public class AccesoDenegadoException extends RuntimeException {

    public AccesoDenegadoException() {
        super("La transaccion no pertenece al usuario autenticado");
    }
}
