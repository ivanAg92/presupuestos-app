import { useState } from 'react'

/**
 * Agrupa los campos de un formulario (un objeto) junto con su mensaje de error. La
 * regla que motiva este hook: el error se borra SOLO el mismo campo cambia (setCampo) o
 * al reiniciar el formulario (reset) -- ambos casos read como "el usuario ya esta
 * actuando distinto, el error viejo ya no aplica".
 *
 * Lo que el hook NO hace a proposito: no borra el error antes de una peticion nueva, ni
 * lo pone despues de una que falla. Eso varia de handler a handler (que mensaje mostrar
 * si falla, que hacer si tiene exito) y forzarlo aca complicaria el hook sin ganar nada
 * -- sigue siendo responsabilidad del handleSubmit llamar form.setError(null) al
 * arrancar y form.setError(mensaje) en el catch, como ya hacian todos.
 */
export function useFormularioConError<T extends Record<string, unknown>>(valoresIniciales: T) {
  const [valores, setValores] = useState<T>(valoresIniciales)
  const [error, setError] = useState<string | null>(null)

  function setCampo<K extends keyof T>(campo: K, valor: T[K]) {
    setValores((actuales) => ({ ...actuales, [campo]: valor }))
    setError(null)
  }

  // Sin argumento vuelve a los valores originales (sirve para "crear"); con argumento
  // permite reiniciar a un valor calculado al momento (sirve para "editar", donde el
  // default depende de props que pueden haber cambiado desde el primer render).
  function reset(valoresNuevos: T = valoresIniciales) {
    setValores(valoresNuevos)
    setError(null)
  }

  return { valores, setCampo, error, setError, reset } as const
}
