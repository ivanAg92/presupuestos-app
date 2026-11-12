package com.presupuestos.presupuestos.client;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Forma del body que espera transacciones-service en POST /api/transacciones. Copia local
 * minima solo para serializar el request (proyectos Maven independientes, sin codigo
 * compartido); refleja los mismos 5 campos de TransaccionRequest alla.
 */
public class CrearTransaccionRequest {

    private String categoria;
    private String tipo;
    private BigDecimal monto;
    private String descripcion;
    private LocalDate fecha;

    public CrearTransaccionRequest(String categoria, String tipo, BigDecimal monto, String descripcion, LocalDate fecha) {
        this.categoria = categoria;
        this.tipo = tipo;
        this.monto = monto;
        this.descripcion = descripcion;
        this.fecha = fecha;
    }

    public String getCategoria() {
        return categoria;
    }

    public String getTipo() {
        return tipo;
    }

    public BigDecimal getMonto() {
        return monto;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public LocalDate getFecha() {
        return fecha;
    }
}
