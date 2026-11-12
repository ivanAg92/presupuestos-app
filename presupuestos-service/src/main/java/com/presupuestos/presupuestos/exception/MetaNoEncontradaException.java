package com.presupuestos.presupuestos.exception;

public class MetaNoEncontradaException extends RuntimeException {

    public MetaNoEncontradaException(Long id) {
        super("No existe una meta de ahorro con id: " + id);
    }
}
