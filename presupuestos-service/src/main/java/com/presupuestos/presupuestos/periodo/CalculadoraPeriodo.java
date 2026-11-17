package com.presupuestos.presupuestos.periodo;

import java.time.LocalDate;
import java.time.YearMonth;

/**
 * Logica pura de calculo de periodos (MENSUAL/QUINCENAL/PERSONALIZADO) para presupuestos
 * con periodo flexible. Sin anotaciones de Spring ni acceso a base de datos a proposito:
 * es solo matematica de fechas, facil de probar de forma aislada (por eso partimos de
 * aca para aprender TDD).
 */
public class CalculadoraPeriodo {

    /**
     * Calcula el rango de fechas de una quincena dentro de un mes/anio.
     * Quincena 1 = dias 1 al 15. Quincena 2 = dia 16 al ultimo dia del mes.
     *
     * El "ultimo dia del mes" se delega en YearMonth.atEndOfMonth() (parte del JDK): no
     * reimplementamos reglas de anios bisiestos nosotros mismos, confiamos en una clase
     * de java.time ya probada para eso.
     *
     * @throws IllegalArgumentException si quincena no es 1 ni 2.
     */
    public RangoFechas calcularRangoQuincenal(int anio, int mes, int quincena) {
        if (quincena != 1 && quincena != 2) {
            throw new IllegalArgumentException("La quincena debe ser 1 o 2, se recibio: " + quincena);
        }

        if (quincena == 1) {
            return new RangoFechas(LocalDate.of(anio, mes, 1), LocalDate.of(anio, mes, 15));
        }

        LocalDate ultimoDiaDelMes = YearMonth.of(anio, mes).atEndOfMonth();
        return new RangoFechas(LocalDate.of(anio, mes, 16), ultimoDiaDelMes);
    }

    /**
     * Calcula el rango de fechas de un mes completo: dia 1 al ultimo dia del mes.
     */
    public RangoFechas calcularRangoMensual(int anio, int mes) {
        LocalDate primerDia = LocalDate.of(anio, mes, 1);
        LocalDate ultimoDia = YearMonth.of(anio, mes).atEndOfMonth();
        return new RangoFechas(primerDia, ultimoDia);
    }

    /**
     * Para periodicidad PERSONALIZADO: el cliente manda las fechas explicitamente, aca solo
     * validamos el invariante minimo (inicio no puede ser posterior a fin). Para
     * MENSUAL/QUINCENAL esto es imposible por construccion; para PERSONALIZADO hay que
     * verificarlo porque viene de afuera.
     *
     * @throws IllegalArgumentException si fin es anterior a inicio.
     */
    public RangoFechas crearRangoPersonalizado(LocalDate inicio, LocalDate fin) {
        if (fin.isBefore(inicio)) {
            throw new IllegalArgumentException(
                    "La fecha fin (" + fin + ") no puede ser anterior a la fecha inicio (" + inicio + ")"
            );
        }
        return new RangoFechas(inicio, fin);
    }

    /**
     * Dos rangos se solapan si cada uno empieza antes (o el mismo dia) de que el otro
     * termine. Rangos adyacentes (uno termina justo el dia antes de que el otro empiece,
     * ej. quincena 1 y quincena 2 del mismo mes) NO se solapan.
     */
    public boolean seSolapan(RangoFechas a, RangoFechas b) {
        return !a.inicio().isAfter(b.fin()) && !a.fin().isBefore(b.inicio());
    }
}
