package com.presupuestos.presupuestos.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public class PresupuestoRequest {

    @NotBlank(message = "El nombre de la categoria es obligatorio")
    private String nombreCategoria;

    @NotNull(message = "El monto limite mensual es obligatorio")
    @Positive(message = "El monto limite mensual debe ser mayor a cero")
    private BigDecimal montoLimiteMensual;

    @NotNull(message = "El mes es obligatorio")
    @Min(value = 1, message = "El mes debe estar entre 1 y 12")
    @Max(value = 12, message = "El mes debe estar entre 1 y 12")
    private Integer mes;

    @NotNull(message = "El anio es obligatorio")
    @Min(value = 2000, message = "El anio debe ser 2000 o posterior")
    private Integer anio;

    public String getNombreCategoria() {
        return nombreCategoria;
    }

    public void setNombreCategoria(String nombreCategoria) {
        this.nombreCategoria = nombreCategoria;
    }

    public BigDecimal getMontoLimiteMensual() {
        return montoLimiteMensual;
    }

    public void setMontoLimiteMensual(BigDecimal montoLimiteMensual) {
        this.montoLimiteMensual = montoLimiteMensual;
    }

    public Integer getMes() {
        return mes;
    }

    public void setMes(Integer mes) {
        this.mes = mes;
    }

    public Integer getAnio() {
        return anio;
    }

    public void setAnio(Integer anio) {
        this.anio = anio;
    }
}
