package com.presupuestos.presupuestos.dto;

import com.presupuestos.presupuestos.entity.Periodicidad;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;

public class ActualizarPresupuestoRequest {

    @NotNull(message = "El monto limite mensual es obligatorio")
    @Positive(message = "El monto limite mensual debe ser mayor a cero")
    private BigDecimal montoLimiteMensual;

    // Opcional: si NO viene, el periodo existente (periodicidad/fechaInicio/fechaFin/
    // mes/anio) no se toca -- solo se actualiza montoLimiteMensual, igual que antes. Si
    // viene, se recalcula el rango completo con CalculadoraPeriodo (mismas reglas que
    // crear()).
    private Periodicidad periodicidad;

    @Min(value = 1, message = "El mes debe estar entre 1 y 12")
    @Max(value = 12, message = "El mes debe estar entre 1 y 12")
    private Integer mes;

    @Min(value = 2000, message = "El anio debe ser 2000 o posterior")
    private Integer anio;

    @Min(value = 1, message = "La quincena debe ser 1 o 2")
    @Max(value = 2, message = "La quincena debe ser 1 o 2")
    private Integer quincena;

    private LocalDate fechaInicio;
    private LocalDate fechaFin;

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
