package com.presupuestos.presupuestos.periodo;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

        // Ejecutar: le pedimos el rango de la quincena 2 de febrero de 2028.
        RangoFechas resultado = calculadora.calcularRangoQuincenal(2028, 2, 2);

        // Verificar: la quincena 2 va del dia 16 al ultimo dia del mes (febrero 2028 tiene 29).
        RangoFechas esperado = new RangoFechas(LocalDate.of(2028, 2, 16), LocalDate.of(2028, 2, 29));
        assertEquals(esperado, resultado);
    }

    @Test
    void quincena1VaDelDia1Al15() {
        CalculadoraPeriodo calculadora = new CalculadoraPeriodo();

        RangoFechas resultado = calculadora.calcularRangoQuincenal(2026, 9, 1);

        RangoFechas esperado = new RangoFechas(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 15));
        assertEquals(esperado, resultado);
    }

    @Test
    void quincenaInvalidaLanzaExcepcion() {
        CalculadoraPeriodo calculadora = new CalculadoraPeriodo();

        assertThrows(IllegalArgumentException.class, () -> calculadora.calcularRangoQuincenal(2026, 9, 3));
    }

    @Test
    void rangoMensualVaDelDia1AlUltimoDiaDelMes() {
        CalculadoraPeriodo calculadora = new CalculadoraPeriodo();

        RangoFechas resultado = calculadora.calcularRangoMensual(2026, 9);

        RangoFechas esperado = new RangoFechas(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30));
        assertEquals(esperado, resultado);
    }

    @Test
    void rangoMensualFebreroBisiestoLlegaHastaEl29() {
        CalculadoraPeriodo calculadora = new CalculadoraPeriodo();

        RangoFechas resultado = calculadora.calcularRangoMensual(2028, 2);

        RangoFechas esperado = new RangoFechas(LocalDate.of(2028, 2, 1), LocalDate.of(2028, 2, 29));
        assertEquals(esperado, resultado);
    }

    @Test
    void rangoPersonalizadoConFechasValidas() {
        CalculadoraPeriodo calculadora = new CalculadoraPeriodo();

        RangoFechas resultado = calculadora.crearRangoPersonalizado(
                LocalDate.of(2026, 3, 10), LocalDate.of(2026, 4, 5)
        );

        RangoFechas esperado = new RangoFechas(LocalDate.of(2026, 3, 10), LocalDate.of(2026, 4, 5));
        assertEquals(esperado, resultado);
    }

    @Test
    void rangoPersonalizadoConFinAnteriorAInicioLanzaExcepcion() {
        CalculadoraPeriodo calculadora = new CalculadoraPeriodo();

        assertThrows(IllegalArgumentException.class, () ->
                calculadora.crearRangoPersonalizado(LocalDate.of(2026, 5, 10), LocalDate.of(2026, 5, 1))
        );
    }

    @Test
    void rangosQueNoSeTocanNoSeSolapan() {
        CalculadoraPeriodo calculadora = new CalculadoraPeriodo();

        boolean solapan = calculadora.seSolapan(
                new RangoFechas(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 10)),
                new RangoFechas(LocalDate.of(2026, 9, 20), LocalDate.of(2026, 9, 30))
        );

        assertFalse(solapan);
    }

    @Test
    void rangosAdyacentesSinHuecoNoSeSolapan() {
        CalculadoraPeriodo calculadora = new CalculadoraPeriodo();

        // Caso real: quincena 1 (1-15) y quincena 2 (16-30) del mismo mes no deben chocar.
        boolean solapan = calculadora.seSolapan(
                new RangoFechas(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 15)),
                new RangoFechas(LocalDate.of(2026, 9, 16), LocalDate.of(2026, 9, 30))
        );

        assertFalse(solapan);
    }

    @Test
    void rangosIdenticosSeSolapan() {
        CalculadoraPeriodo calculadora = new CalculadoraPeriodo();

        boolean solapan = calculadora.seSolapan(
                new RangoFechas(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30)),
                new RangoFechas(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30))
        );

        assertTrue(solapan);
    }

    @Test
    void rangoContenidoDentroDeOtroSeSolapa() {
        CalculadoraPeriodo calculadora = new CalculadoraPeriodo();

        boolean solapan = calculadora.seSolapan(
                new RangoFechas(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30)),
                new RangoFechas(LocalDate.of(2026, 9, 10), LocalDate.of(2026, 9, 20))
        );

        assertTrue(solapan);
    }

    @Test
    void rangosParcialmenteSuperpuestosSeSolapan() {
        CalculadoraPeriodo calculadora = new CalculadoraPeriodo();

        boolean solapan = calculadora.seSolapan(
                new RangoFechas(LocalDate.of(2026, 9, 10), LocalDate.of(2026, 9, 20)),
                new RangoFechas(LocalDate.of(2026, 9, 15), LocalDate.of(2026, 9, 25))
        );

        assertTrue(solapan);
    }
}
