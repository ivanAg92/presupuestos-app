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
     */
    public RangoFechas calcularRangoQuincenal(int anio, int mes, int quincena) {
        if (quincena == 1) {
            return new RangoFechas(LocalDate.of(anio, mes, 1), LocalDate.of(anio, mes, 15));
        }

        LocalDate ultimoDiaDelMes = YearMonth.of(anio, mes).atEndOfMonth();
        return new RangoFechas(LocalDate.of(anio, mes, 16), ultimoDiaDelMes);
    }
}
