package com.presupuestos.presupuestos.exception;

public class MetaDuplicadaException extends RuntimeException {

    public MetaDuplicadaException(String nombre) {
        super("Ya existe una meta de ahorro llamada '" + nombre + "'");
    }
}
