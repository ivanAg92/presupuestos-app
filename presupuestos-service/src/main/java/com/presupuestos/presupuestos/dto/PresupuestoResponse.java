package com.presupuestos.presupuestos.dto;

import com.presupuestos.presupuestos.entity.Periodicidad;
import com.presupuestos.presupuestos.entity.Presupuesto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class PresupuestoResponse {

    private Long id;
    private Long usuarioId;
    private String nombreCategoria;
    private BigDecimal montoLimiteMensual;
    private Periodicidad periodicidad;
    private LocalDate fechaInicio;
    private LocalDate fechaFin;
    // Mantenidos para no romper al frontend actual: solo poblados cuando periodicidad
    // = MENSUAL (null para QUINCENAL/PERSONALIZADO).
    private Integer mes;
    private Integer anio;
    private LocalDateTime fechaCreacion;

    public PresupuestoResponse() {
    }

    public static PresupuestoResponse desde(Presupuesto presupuesto) {
        PresupuestoResponse response = new PresupuestoResponse();
        response.id = presupuesto.getId();
        response.usuarioId = presupuesto.getUsuarioId();
        response.nombreCategoria = presupuesto.getNombreCategoria();
        response.montoLimiteMensual = presupuesto.getMontoLimiteMensual();
        response.periodicidad = presupuesto.getPeriodicidad();
        response.fechaInicio = presupuesto.getFechaInicio();
        response.fechaFin = presupuesto.getFechaFin();
        response.mes = presupuesto.getMes();
        response.anio = presupuesto.getAnio();
        response.fechaCreacion = presupuesto.getFechaCreacion();
        return response;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public void setUsuarioId(Long usuarioId) {
        this.usuarioId = usuarioId;
    }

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

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }
}
