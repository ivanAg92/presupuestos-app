package com.presupuestos.presupuestos.client;

import java.math.BigDecimal;

/**
 * Forma del JSON que devuelve transacciones-service en GET /api/transacciones/total-gastado.
 * Copia local minima solo para deserializar la respuesta (proyectos Maven independientes,
 * sin codigo compartido).
 */
public class TotalGastadoResponse {

    private BigDecimal totalGastado;

    public TotalGastadoResponse() {
    }

    public BigDecimal getTotalGastado() {
        return totalGastado;
    }

    public void setTotalGastado(BigDecimal totalGastado) {
        this.totalGastado = totalGastado;
    }
}
