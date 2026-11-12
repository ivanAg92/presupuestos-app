package com.presupuestos.presupuestos.client;

import java.math.BigDecimal;

/**
 * Forma del JSON que devuelve transacciones-service en GET /api/transacciones/total-por-categoria.
 * Copia local minima solo para deserializar la respuesta (proyectos Maven independientes,
 * sin codigo compartido).
 */
public class TotalPorCategoriaResponse {

    private BigDecimal total;

    public TotalPorCategoriaResponse() {
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }
}
