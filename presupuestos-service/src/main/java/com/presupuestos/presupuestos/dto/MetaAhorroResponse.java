package com.presupuestos.presupuestos.dto;

import com.presupuestos.presupuestos.entity.MetaAhorro;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class MetaAhorroResponse {

    private Long id;
    private Long usuarioId;
    private String nombre;
    private BigDecimal montoObjetivo;
    private LocalDate fechaObjetivo;
    private LocalDateTime fechaCreacion;

    public MetaAhorroResponse() {
    }

    public static MetaAhorroResponse desde(MetaAhorro meta) {
        MetaAhorroResponse response = new MetaAhorroResponse();
        response.id = meta.getId();
        response.usuarioId = meta.getUsuarioId();
        response.nombre = meta.getNombre();
        response.montoObjetivo = meta.getMontoObjetivo();
        response.fechaObjetivo = meta.getFechaObjetivo();
        response.fechaCreacion = meta.getFechaCreacion();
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

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public BigDecimal getMontoObjetivo() {
        return montoObjetivo;
    }

    public void setMontoObjetivo(BigDecimal montoObjetivo) {
        this.montoObjetivo = montoObjetivo;
    }

    public LocalDate getFechaObjetivo() {
        return fechaObjetivo;
    }

    public void setFechaObjetivo(LocalDate fechaObjetivo) {
        this.fechaObjetivo = fechaObjetivo;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }
}
