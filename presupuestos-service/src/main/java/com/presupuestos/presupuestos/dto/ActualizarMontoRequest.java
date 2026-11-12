package com.presupuestos.presupuestos.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public class ActualizarMontoRequest {

    @NotNull(message = "El monto limite mensual es obligatorio")
    @Positive(message = "El monto limite mensual debe ser mayor a cero")
    private BigDecimal montoLimiteMensual;

    public BigDecimal getMontoLimiteMensual() {
        return montoLimiteMensual;
    }

    public void setMontoLimiteMensual(BigDecimal montoLimiteMensual) {
        this.montoLimiteMensual = montoLimiteMensual;
    }
}
