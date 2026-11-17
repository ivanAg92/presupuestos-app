package com.presupuestos.presupuestos.periodo;

import java.time.LocalDate;

/**
 * Un rango de fechas inclusivo: desde "inicio" hasta "fin", ambos incluidos.
 * Al ser un record, Java genera automaticamente equals()/hashCode() comparando
 * "inicio" y "fin" por valor -- necesario para que assertEquals() en los tests compare
 * fechas, no identidad de objeto.
 */
public record RangoFechas(LocalDate inicio, LocalDate fin) {
}
