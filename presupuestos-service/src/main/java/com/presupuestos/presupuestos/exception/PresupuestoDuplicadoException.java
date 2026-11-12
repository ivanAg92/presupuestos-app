package com.presupuestos.presupuestos.exception;

public class PresupuestoDuplicadoException extends RuntimeException {

    public PresupuestoDuplicadoException(String nombreCategoria, Integer mes, Integer anio) {
        super("Ya existe un presupuesto para la categoria '" + nombreCategoria + "' en " + mes + "/" + anio);
    }
}
