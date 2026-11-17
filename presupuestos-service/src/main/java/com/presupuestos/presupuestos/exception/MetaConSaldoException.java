package com.presupuestos.presupuestos.exception;

import java.math.BigDecimal;

public class MetaConSaldoException extends RuntimeException {

    public MetaConSaldoException(BigDecimal acumulado) {
        super("No se puede eliminar la meta: todavia tiene un saldo acumulado de " + acumulado
                + ". Hace un retiro total primero.");
    }
}
