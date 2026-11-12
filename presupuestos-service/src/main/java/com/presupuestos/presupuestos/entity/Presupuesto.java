package com.presupuestos.presupuestos.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "presupuestos",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_presupuesto_usuario_categoria_periodo",
                columnNames = {"usuario_id", "nombre_categoria", "mes", "anio"}
        )
)
public class Presupuesto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(name = "nombre_categoria", nullable = false)
    private String nombreCategoria;

    @Column(name = "monto_limite_mensual", nullable = false)
    private BigDecimal montoLimiteMensual;

    @Column(nullable = false)
    private Integer mes;

    @Column(nullable = false)
    private Integer anio;

    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private LocalDateTime fechaCreacion;

    public Presupuesto() {
    }

    public Presupuesto(Long usuarioId, String nombreCategoria, BigDecimal montoLimiteMensual, Integer mes, Integer anio) {
        this.usuarioId = usuarioId;
        this.nombreCategoria = nombreCategoria;
        this.montoLimiteMensual = montoLimiteMensual;
        this.mes = mes;
        this.anio = anio;
    }

    @PrePersist
    protected void alPersistir() {
        this.fechaCreacion = LocalDateTime.now();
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
