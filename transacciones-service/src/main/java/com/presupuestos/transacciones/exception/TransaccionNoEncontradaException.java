package com.presupuestos.transacciones.exception;

public class TransaccionNoEncontradaException extends RuntimeException {

    public TransaccionNoEncontradaException(Long id) {
        super("No existe una transaccion con id: " + id);
    }
}
