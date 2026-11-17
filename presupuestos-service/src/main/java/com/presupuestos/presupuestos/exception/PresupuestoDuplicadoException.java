package com.presupuestos.presupuestos.exception;

import java.time.LocalDate;

public class PresupuestoDuplicadoException extends RuntimeException {

    public PresupuestoDuplicadoException(String nombreCategoria, LocalDate fechaInicio, LocalDate fechaFin) {
        super("Ya existe un presupuesto para la categoria '" + nombreCategoria
                + "' que se superpone con el periodo " + fechaInicio + " a " + fechaFin);
    }
}
