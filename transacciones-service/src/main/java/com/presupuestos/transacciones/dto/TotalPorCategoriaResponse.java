package com.presupuestos.transacciones.dto;

import java.math.BigDecimal;

public class TotalPorCategoriaResponse {

    private BigDecimal total;

    public TotalPorCategoriaResponse() {
    }

    public TotalPorCategoriaResponse(BigDecimal total) {
        this.total = total;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }
}
