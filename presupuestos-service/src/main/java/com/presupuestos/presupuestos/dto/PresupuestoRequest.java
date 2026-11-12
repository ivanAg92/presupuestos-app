package com.presupuestos.presupuestos.dto;

import com.presupuestos.presupuestos.entity.Periodicidad;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;

public class PresupuestoRequest {

    @NotBlank(message = "El nombre de la categoria es obligatorio")
    private String nombreCategoria;

    @NotNull(message = "El monto limite mensual es obligatorio")
    @Positive(message = "El monto limite mensual debe ser mayor a cero")
    private BigDecimal montoLimiteMensual;

    // Opcional: si no viene, se trata como MENSUAL (compatibilidad con clientes
    // existentes que todavia no conocen el concepto de periodicidad).
    private Periodicidad periodicidad;

    // Obligatorios solo para MENSUAL y QUINCENAL (verificado en el service, no aca,
    // porque la obligatoriedad depende de "periodicidad").
    @Min(value = 1, message = "El mes debe estar entre 1 y 12")
    @Max(value = 12, message = "El mes debe estar entre 1 y 12")
    private Integer mes;

    @Min(value = 2000, message = "El anio debe ser 2000 o posterior")
    private Integer anio;

    // Obligatorio solo para QUINCENAL.
    @Min(value = 1, message = "La quincena debe ser 1 o 2")
    @Max(value = 2, message = "La quincena debe ser 1 o 2")
    private Integer quincena;

    // Obligatorios solo para PERSONALIZADO.
    private LocalDate fechaInicio;
    private LocalDate fechaFin;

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

    public Periodicidad getPeriodicidad() {
        return periodicidad;
    }

    public void setPeriodicidad(Periodicidad periodicidad) {
        this.periodicidad = periodicidad;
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

    public Integer getQuincena() {
        return quincena;
    }

    public void setQuincena(Integer quincena) {
        this.quincena = quincena;
    }

    public LocalDate getFechaInicio() {
        return fechaInicio;
    }

    public void setFechaInicio(LocalDate fechaInicio) {
        this.fechaInicio = fechaInicio;
    }

    public LocalDate getFechaFin() {
        return fechaFin;
    }

    public void setFechaFin(LocalDate fechaFin) {
        this.fechaFin = fechaFin;
    }
}
