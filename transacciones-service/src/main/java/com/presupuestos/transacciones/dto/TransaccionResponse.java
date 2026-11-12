package com.presupuestos.transacciones.dto;

import com.presupuestos.transacciones.entity.TipoTransaccion;
import com.presupuestos.transacciones.entity.Transaccion;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class TransaccionResponse {

    private Long id;
    private Long usuarioId;
    private String categoria;
    private TipoTransaccion tipo;
    private BigDecimal monto;
    private String descripcion;
    private LocalDate fecha;
    private Integer mes;
    private Integer anio;
    private LocalDateTime fechaCreacion;

    public TransaccionResponse() {
    }

    public TransaccionResponse(Long id, Long usuarioId, String categoria, TipoTransaccion tipo, BigDecimal monto,
                                String descripcion, LocalDate fecha, Integer mes, Integer anio,
                                LocalDateTime fechaCreacion) {
        this.id = id;
        this.usuarioId = usuarioId;
        this.categoria = categoria;
        this.tipo = tipo;
        this.monto = monto;
        this.descripcion = descripcion;
        this.fecha = fecha;
        this.mes = mes;
        this.anio = anio;
        this.fechaCreacion = fechaCreacion;
    }

    public static TransaccionResponse desde(Transaccion transaccion) {
        return new TransaccionResponse(
                transaccion.getId(),
                transaccion.getUsuarioId(),
                transaccion.getCategoria(),
                transaccion.getTipo(),
                transaccion.getMonto(),
                transaccion.getDescripcion(),
                transaccion.getFecha(),
                transaccion.getMes(),
                transaccion.getAnio(),
                transaccion.getFechaCreacion()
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

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    public TipoTransaccion getTipo() {
        return tipo;
    }

    public void setTipo(TipoTransaccion tipo) {
        this.tipo = tipo;
    }

    public BigDecimal getMonto() {
        return monto;
    }

    public void setMonto(BigDecimal monto) {
        this.monto = monto;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public void setFecha(LocalDate fecha) {
        this.fecha = fecha;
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
