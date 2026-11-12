package com.presupuestos.presupuestos.exception;

import java.math.BigDecimal;

public class SaldoInsuficienteException extends RuntimeException {

    public SaldoInsuficienteException(BigDecimal monto, BigDecimal acumulado) {
        super("No se puede retirar " + monto + ": el saldo acumulado actual es " + acumulado);
    }
}
