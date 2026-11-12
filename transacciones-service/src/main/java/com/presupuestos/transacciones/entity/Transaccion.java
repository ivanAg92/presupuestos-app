package com.presupuestos.transacciones.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "transacciones")
public class Transaccion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(nullable = false)
    private String categoria;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoTransaccion tipo;

    @Column(nullable = false)
    private BigDecimal monto;

    // Opcional: sin restriccion de nullable.
    @Column
    private String descripcion;

    @Column(nullable = false)
    private LocalDate fecha;

    // Derivados de "fecha" en @PrePersist/@PreUpdate. Nunca los debe mandar el cliente
    // (eso se garantiza en la capa de DTO: TransaccionRequest/ActualizarTransaccionRequest
    // no tienen campos mes/anio).
    @Column(nullable = false)
    private Integer mes;

    @Column(nullable = false)
    private Integer anio;

    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private LocalDateTime fechaCreacion;

    public Transaccion() {
    }

    public Transaccion(Long usuarioId, String categoria, TipoTransaccion tipo, BigDecimal monto,
                        String descripcion, LocalDate fecha) {
        this.usuarioId = usuarioId;
        this.categoria = categoria;
        this.tipo = tipo;
        this.monto = monto;
        this.descripcion = descripcion;
        this.fecha = fecha;
    }

    @PrePersist
    protected void alCrear() {
        derivarMesYAnio();
        this.fechaCreacion = LocalDateTime.now();
    }

    /**
     * @PrePersist NO se dispara en un UPDATE. El PUT reemplaza "fecha", asi que hace falta
     * volver a derivar mes/anio aca tambien (fechaCreacion no se toca: la columna es
     * updatable=false, y ademas no corresponde pisarla en una edicion).
     */
    @PreUpdate
    protected void alActualizar() {
        derivarMesYAnio();
    }

    private void derivarMesYAnio() {
        if (fecha != null) {
            this.mes = fecha.getMonthValue();
            this.anio = fecha.getYear();
        }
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
