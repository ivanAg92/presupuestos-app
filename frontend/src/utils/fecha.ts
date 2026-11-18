export const MESES_ABREV = [
  'ene', 'feb', 'mar', 'abr', 'may', 'jun',
  'jul', 'ago', 'sep', 'oct', 'nov', 'dic',
]

export interface FechaPartes {
  dia: number
  mes: number
  anio: number
}

/**
 * Parsea un string "YYYY-MM-DD" (el formato que devuelven los 3 backends) a sus partes
 * numericas sin pasar por `new Date(...)`. `new Date("2026-11-16")` se interpreta como
 * medianoche UTC, y al pedir despues .getDate()/.getMonth() en una zona horaria con
 * offset negativo el dia puede aparecer corrido uno para atras. Partir el string a mano
 * evita ese bug por completo (mismo motivo por el que TransaccionesPage.formatearFecha
 * tampoco usa Date).
 */
export function parsearFechaLocal(fecha: string): FechaPartes {
  const [anio, mes, dia] = fecha.split('-').map(Number)
  return { dia, mes, anio }
}

export function capitalizar(texto: string): string {
  return texto.charAt(0).toUpperCase() + texto.slice(1)
}

/**
 * Ultimo dia del mes (1-12) dado. A diferencia de parsearFechaLocal, esta construccion
 * de Date es segura: usa el constructor NUMERICO (anio, mesIndex, dia), no el parseo de
 * un string -- ese constructor y sus getters trabajan en hora local de punta a punta,
 * sin el corrimiento de zona horaria que tiene `new Date("YYYY-MM-DD")`. El truco es
 * pedir el "dia 0" del mes siguiente (mes, sin restarle 1, porque el indice 0-based del
 * mes siguiente coincide con el numero 1-based del mes actual).
 */
export function ultimoDiaDelMes(anio: number, mes: number): number {
  return new Date(anio, mes, 0).getDate()
}
