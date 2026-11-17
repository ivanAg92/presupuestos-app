package com.presupuestos.presupuestos.dto;

import com.presupuestos.presupuestos.entity.MetaAhorro;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

public class ResumenMetaAhorroResponse {

    private Long metaId;
    private String nombre;
    private BigDecimal montoObjetivo;
    private LocalDate fechaObjetivo;

    // Nullable a proposito: null = "no se pudo calcular todavia", nunca 0/false.
    private BigDecimal acumulado;
    private BigDecimal faltante;
    private Double porcentaje;
    private Boolean completada;

    // Nunca null: indica si los 4 campos de arriba son confiables o no.
    private boolean calculoDisponible;

    public ResumenMetaAhorroResponse() {
    }

    /**
     * @param acumulado INGRESOS - GASTOS de la categoria == nombre de la meta, o null si
     *                   no se pudo calcular (ver TransaccionesClient.obtenerAcumulado).
     */
    public static ResumenMetaAhorroResponse desde(MetaAhorro meta, BigDecimal acumulado) {
        ResumenMetaAhorroResponse response = new ResumenMetaAhorroResponse();
        response.metaId = meta.getId();
        response.nombre = meta.getNombre();
        response.montoObjetivo = meta.getMontoObjetivo();
        response.fechaObjetivo = meta.getFechaObjetivo();

        if (acumulado != null) {
            response.acumulado = acumulado;
            response.faltante = meta.getMontoObjetivo().subtract(acumulado);
            response.porcentaje = acumulado
                    .divide(meta.getMontoObjetivo(), 4, RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(100))
                    .doubleValue();
            response.completada = acumulado.compareTo(meta.getMontoObjetivo()) >= 0;
            response.calculoDisponible = true;
        } else {
            response.acumulado = null;
            response.faltante = null;
            response.porcentaje = null;
            response.completada = null;
            response.calculoDisponible = false;
        }

        return response;
    }

    public Long getMetaId() {
        return metaId;
    }

    public void setMetaId(Long metaId) {
        this.metaId = metaId;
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

    public BigDecimal getAcumulado() {
        return acumulado;
    }

    public void setAcumulado(BigDecimal acumulado) {
        this.acumulado = acumulado;
    }

    public BigDecimal getFaltante() {
        return faltante;
    }

    public void setFaltante(BigDecimal faltante) {
        this.faltante = faltante;
    }

    public Double getPorcentaje() {
        return porcentaje;
    }

    public void setPorcentaje(Double porcentaje) {
        this.porcentaje = porcentaje;
    }

    public Boolean getCompletada() {
        return completada;
    }

    public void setCompletada(Boolean completada) {
        this.completada = completada;
    }

    public boolean isCalculoDisponible() {
        return calculoDisponible;
    }

    public void setCalculoDisponible(boolean calculoDisponible) {
        this.calculoDisponible = calculoDisponible;
    }
}
