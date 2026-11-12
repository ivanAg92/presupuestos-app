package com.presupuestos.presupuestos.dto;

import com.presupuestos.presupuestos.entity.Presupuesto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class PresupuestoResponse {

    private Long id;
    private Long usuarioId;
    private String nombreCategoria;
    private BigDecimal montoLimiteMensual;
    private Integer mes;
    private Integer anio;
    private LocalDateTime fechaCreacion;

    public PresupuestoResponse() {
    }

    public PresupuestoResponse(Long id, Long usuarioId, String nombreCategoria, BigDecimal montoLimiteMensual,
                                Integer mes, Integer anio, LocalDateTime fechaCreacion) {
        this.id = id;
        this.usuarioId = usuarioId;
        this.nombreCategoria = nombreCategoria;
        this.montoLimiteMensual = montoLimiteMensual;
        this.mes = mes;
        this.anio = anio;
        this.fechaCreacion = fechaCreacion;
    }

    public static PresupuestoResponse desde(Presupuesto presupuesto) {
        return new PresupuestoResponse(
                presupuesto.getId(),
                presupuesto.getUsuarioId(),
                presupuesto.getNombreCategoria(),
                presupuesto.getMontoLimiteMensual(),
                presupuesto.getMes(),
                presupuesto.getAnio(),
                presupuesto.getFechaCreacion()
        );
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
