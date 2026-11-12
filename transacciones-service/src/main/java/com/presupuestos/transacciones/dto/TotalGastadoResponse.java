package com.presupuestos.transacciones.dto;

import java.math.BigDecimal;

public class TotalGastadoResponse {

    private BigDecimal totalGastado;

    public TotalGastadoResponse() {
    }

    public TotalGastadoResponse(BigDecimal totalGastado) {
        this.totalGastado = totalGastado;
    }

    public BigDecimal getTotalGastado() {
        return totalGastado;
    }

    public void setTotalGastado(BigDecimal totalGastado) {
        this.totalGastado = totalGastado;
    }
}
