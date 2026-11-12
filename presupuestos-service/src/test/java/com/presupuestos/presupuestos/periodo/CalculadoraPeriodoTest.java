package com.presupuestos.presupuestos.periodo;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CalculadoraPeriodoTest {

    @Test
    void quincena2DeNoviembre2026VaDel16Al30() {
        // Preparar: la calculadora que vamos a probar.
        CalculadoraPeriodo calculadora = new CalculadoraPeriodo();

        // Ejecutar: le pedimos el rango de la quincena 2 de noviembre de 2026.
        RangoFechas resultado = calculadora.calcularRangoQuincenal(2026, 11, 2);

        // Verificar: la quincena 2 va del dia 16 al ultimo dia del mes (noviembre tiene 30).
        RangoFechas esperado = new RangoFechas(LocalDate.of(2026, 11, 16), LocalDate.of(2026, 11, 30));
        assertEquals(esperado, resultado);
    }
    
    @Test
    void quincenaFebreroAnioBisiesto() {
        // Preparar: la calculadora que vamos a probar.
        CalculadoraPeriodo calculadora = new CalculadoraPeriodo();

        // Ejecutar: le pedimos el rango de la quincena febrero
        RangoFechas resultado = calculadora.calcularRangoQuincenal(2028, 02, 2);

        // Verificar: la quincena 2 va del dia 16 al ultimo dia del mes (febrero 2028 tiene 29).
        RangoFechas esperado = new RangoFechas(LocalDate.of(2028, 02, 16), LocalDate.of(2028, 02, 29));
        assertEquals(esperado, resultado);
    }
}
