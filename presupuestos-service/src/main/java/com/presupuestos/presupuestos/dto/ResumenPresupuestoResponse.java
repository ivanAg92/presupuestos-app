package com.presupuestos.presupuestos.dto;

import com.presupuestos.presupuestos.entity.Periodicidad;
import com.presupuestos.presupuestos.entity.Presupuesto;

import java.math.BigDecimal;
import java.time.LocalDate;

public class ResumenPresupuestoResponse {

    private Long presupuestoId;
    private String nombreCategoria;
    private Periodicidad periodicidad;
    private LocalDate fechaInicio;
    private LocalDate fechaFin;
    // Solo poblados cuando periodicidad = MENSUAL (null para QUINCENAL/PERSONALIZADO).
    private Integer mes;
    private Integer anio;
    private BigDecimal montoLimiteMensual;

    // Nullable a proposito: null = "no se pudo calcular todavia", nunca 0/false.
    private BigDecimal totalGastado;
    private BigDecimal disponible;
    private Boolean excedido;

    // Nunca null: indica si los 3 campos de arriba son confiables o no.
    private boolean calculoDisponible;

    public ResumenPresupuestoResponse() {
    }

    /**
     * @param totalGastado el total devuelto por transacciones-service, o null si la llamada
     *                      fallo (timeout, conexion rechazada, respuesta no-2xx, etc).
     */
    public static ResumenPresupuestoResponse desde(Presupuesto presupuesto, BigDecimal totalGastado) {
        ResumenPresupuestoResponse response = new ResumenPresupuestoResponse();
        response.presupuestoId = presupuesto.getId();
        response.nombreCategoria = presupuesto.getNombreCategoria();
        response.periodicidad = presupuesto.getPeriodicidad();
        response.fechaInicio = presupuesto.getFechaInicio();
        response.fechaFin = presupuesto.getFechaFin();
        response.mes = presupuesto.getMes();
        response.anio = presupuesto.getAnio();
        response.montoLimiteMensual = presupuesto.getMontoLimiteMensual();

        if (totalGastado != null) {
            response.totalGastado = totalGastado;
            response.disponible = presupuesto.getMontoLimiteMensual().subtract(totalGastado);
            response.excedido = totalGastado.compareTo(presupuesto.getMontoLimiteMensual()) > 0;
            response.calculoDisponible = true;
        } else {
            response.totalGastado = null;
            response.disponible = null;
            response.excedido = null;
            response.calculoDisponible = false;
        }

        return response;
    }

    public Long getPresupuestoId() {
        return presupuestoId;
    }

    public void setPresupuestoId(Long presupuestoId) {
        this.presupuestoId = presupuestoId;
    }

    public String getNombreCategoria() {
        return nombreCategoria;
    }

    public void setNombreCategoria(String nombreCategoria) {
        this.nombreCategoria = nombreCategoria;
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

    public BigDecimal getMontoLimiteMensual() {
        return montoLimiteMensual;
    }

    public void setMontoLimiteMensual(BigDecimal montoLimiteMensual) {
        this.montoLimiteMensual = montoLimiteMensual;
    }

    public BigDecimal getTotalGastado() {
        return totalGastado;
    }

    public void setTotalGastado(BigDecimal totalGastado) {
        this.totalGastado = totalGastado;
    }

    public BigDecimal getDisponible() {
        return disponible;
    }

    public void setDisponible(BigDecimal disponible) {
        this.disponible = disponible;
    }

    public Boolean getExcedido() {
        return excedido;
    }

    public void setExcedido(Boolean excedido) {
        this.excedido = excedido;
    }

    public boolean isCalculoDisponible() {
        return calculoDisponible;
    }

    public void setCalculoDisponible(boolean calculoDisponible) {
        this.calculoDisponible = calculoDisponible;
    }
}
