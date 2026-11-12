package com.presupuestos.presupuestos.exception;

public class PresupuestoNoEncontradoException extends RuntimeException {

    public PresupuestoNoEncontradoException(Long id) {
        super("No existe un presupuesto con id: " + id);
    }
}
