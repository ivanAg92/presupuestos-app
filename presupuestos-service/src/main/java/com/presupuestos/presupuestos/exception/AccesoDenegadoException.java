package com.presupuestos.presupuestos.exception;

public class AccesoDenegadoException extends RuntimeException {

    public AccesoDenegadoException() {
        super("El presupuesto no pertenece al usuario autenticado");
    }
}
