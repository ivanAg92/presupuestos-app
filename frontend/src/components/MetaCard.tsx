import { useEffect, useRef, useState, type FormEvent } from 'react'
import {
  actualizarMeta,
  eliminarMeta,
  obtenerResumenMeta,
  retirarDeMeta,
  type MetaAhorroResponse,
  type ResumenMetaAhorroResponse,
} from '../api/metasApi'
import { crearTransaccion } from '../api/transaccionesApi'
import { MESES_ABREV, parsearFechaLocal } from '../utils/fecha'
import { useFormularioConError } from '../hooks/useFormularioConError'

function formatearMonto(monto: number): string {
  return monto.toLocaleString('es-AR', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

function formatearFechaObjetivo(fecha: string): string {
  const { dia, mes, anio } = parsearFechaLocal(fecha)
  return `${dia} ${MESES_ABREV[mes - 1]} ${anio}`
}

// editar/aportar/retirar son mutuamente excluyentes (un solo formulario secundario
// abierto a la vez en la tarjeta) -- un enum evita el estado imposible de tener dos
// booleanos independientes en true al mismo tiempo.
type Modo = 'ninguno' | 'editar' | 'aportar' | 'retirar'

const DURACION_AVISO_SALDO_MS = 5000

interface Props {
  meta: MetaAhorroResponse
  token: string
  onCambio: () => void
}

export function MetaCard({ meta, token, onCambio }: Props) {
  const [resumen, setResumen] = useState<ResumenMetaAhorroResponse | null>(null)
  const [cargando, setCargando] = useState(true)
  const [errorResumen, setErrorResumen] = useState(false)

  const [modo, setModo] = useState<Modo>('ninguno')
  const [procesando, setProcesando] = useState(false)
  // Eliminar no tiene campos que "tocar", asi que no tiene sentido pedirle a
  // useFormularioConError que borre ese error por cambio de campo -- se queda como un
  // useState aparte, igual que en PresupuestoCard.
  const [errorEliminar, setErrorEliminar] = useState<string | null>(null)
  const [eliminando, setEliminando] = useState(false)

  // Aviso transitorio ("primero retira el saldo...") que se muestra SOLO al hacer clic
  // en Eliminar con saldo distinto de cero, y se borra solo -- a diferencia de
  // errorEliminar (una falla real del backend), este es apenas una guia, no tiene
  // sentido que ensucie la tarjeta para siempre.
  const [avisoSaldo, setAvisoSaldo] = useState<string | null>(null)
  const avisoSaldoTimeoutRef = useRef<ReturnType<typeof setTimeout> | null>(null)

  useEffect(() => {
    return () => {
      if (avisoSaldoTimeoutRef.current) clearTimeout(avisoSaldoTimeoutRef.current)
    }
  }, [])

  // Cada sub-formulario tiene su PROPIO error (useFormularioConError), no uno
  // compartido entre los tres: asi, cambiar de "aportar" a "retirar" nunca arrastra un
  // error viejo que ya no tiene nada que ver con el formulario que se esta mostrando.
  const formEditar = useFormularioConError({
    montoObjetivo: String(meta.montoObjetivo),
    fechaObjetivo: meta.fechaObjetivo ?? '',
  })
  const formAporte = useFormularioConError({ monto: '', descripcion: '' })
  const formRetiro = useFormularioConError({ monto: '', descripcion: '' })

  // Una peticion por tarjeta, independiente de las demas (mismo patron que PresupuestoCard).
  useEffect(() => {
    let cancelado = false

    setCargando(true)
    setErrorResumen(false)

    obtenerResumenMeta(token, meta.id)
      .then((datos) => {
        if (!cancelado) setResumen(datos)
      })
      .catch(() => {
        if (!cancelado) setErrorResumen(true)
      })
      .finally(() => {
        if (!cancelado) setCargando(false)
      })

    return () => {
      cancelado = true
    }
  }, [token, meta.id])

  const noSePudoCalcular = errorResumen || (resumen !== null && !resumen.calculoDisponible)

  // Refetch imperativo (no el del mount): usado despues de un aporte (crearTransaccion
  // no devuelve el resumen actualizado) y despues de un retiro fallido (el resultado
  // puede ser incierto -- ver handleRetirar -- asi que conviene preguntar el saldo real
  // en vez de asumir que no paso nada).
  async function refrescarResumen() {
    try {
      const datos = await obtenerResumenMeta(token, meta.id)
      setResumen(datos)
      setErrorResumen(false)
    } catch {
      setErrorResumen(true)
    }
  }

  // Cambiar de formulario con los botones Editar/Aportar/Retirar (sin pasar por
  // "Cancelar") tambien debe limpiar el que se abandona -- si no, reabrirlo mas tarde
  // mostraria un borrador o un error que ya no tienen sentido.
  function abrir(nuevoModo: Modo) {
    if (nuevoModo !== 'editar') {
      formEditar.reset({ montoObjetivo: String(meta.montoObjetivo), fechaObjetivo: meta.fechaObjetivo ?? '' })
    }
    if (nuevoModo !== 'aportar') formAporte.reset()
    if (nuevoModo !== 'retirar') formRetiro.reset()
    // El aviso de "primero retira el saldo" ya no tiene sentido si el usuario paso a
    // hacer otra cosa (incluido reabrir Editar) -- se borra junto con todo lo demas.
    ocultarAvisoSaldo()
    setModo(nuevoModo)
  }

  function ocultarAvisoSaldo() {
    if (avisoSaldoTimeoutRef.current) {
      clearTimeout(avisoSaldoTimeoutRef.current)
      avisoSaldoTimeoutRef.current = null
    }
    setAvisoSaldo(null)
  }

  function mostrarAvisoSaldo(mensaje: string) {
    setAvisoSaldo(mensaje)
    if (avisoSaldoTimeoutRef.current) clearTimeout(avisoSaldoTimeoutRef.current)
    avisoSaldoTimeoutRef.current = setTimeout(() => setAvisoSaldo(null), DURACION_AVISO_SALDO_MS)
  }

  function cerrarFormularios() {
    abrir('ninguno')
  }

  async function handleGuardarEdicion(event: FormEvent) {
    event.preventDefault()
    formEditar.setError(null)
    setProcesando(true)

    try {
      await actualizarMeta(token, meta.id, {
        // Inmutable: se manda igual al guardado (el backend lo exige en el body), nunca
        // editable desde este formulario.
        nombre: meta.nombre,
        montoObjetivo: Number(formEditar.valores.montoObjetivo),
        fechaObjetivo: formEditar.valores.fechaObjetivo || undefined,
      })
      cerrarFormularios()
      onCambio()
    } catch (err) {
      formEditar.setError(err instanceof Error ? err.message : 'Error inesperado al actualizar la meta')
    } finally {
      setProcesando(false)
    }
  }

  async function handleAportar(event: FormEvent) {
    event.preventDefault()
    formAporte.setError(null)
    setProcesando(true)

    try {
      await crearTransaccion(token, {
        categoria: meta.nombre,
        tipo: 'INGRESO',
        monto: Number(formAporte.valores.monto),
        descripcion: formAporte.valores.descripcion || undefined,
        fecha: new Date().toISOString().slice(0, 10),
      })
      cerrarFormularios()
      await refrescarResumen()
    } catch (err) {
      formAporte.setError(err instanceof Error ? err.message : 'Error inesperado al registrar el aporte')
    } finally {
      setProcesando(false)
    }
  }

  async function handleRetirar(event: FormEvent) {
    event.preventDefault()
    formRetiro.setError(null)
    setProcesando(true)

    try {
      // El backend devuelve el resumen YA actualizado (no hace falta pedirlo de nuevo).
      const nuevoResumen = await retirarDeMeta(token, meta.id, {
        monto: Number(formRetiro.valores.monto),
        descripcion: formRetiro.valores.descripcion || undefined,
      })
      setResumen(nuevoResumen)
      setErrorResumen(false)
      cerrarFormularios()
    } catch (err) {
      // El mensaje ya viene completo desde el backend para los 4 casos: 409 (monto >
      // saldo), 503 (no se pudo verificar el saldo) y 502 en sus dos variantes ("el
      // retiro NO se realizo" vs "resultado incierto, revisa el saldo antes de
      // reintentar") -- no hace falta reinterpretar el status aca.
      formRetiro.setError(err instanceof Error ? err.message : 'Error inesperado al procesar el retiro')
      // Por si el resultado fue incierto: preguntamos el saldo real en vez de asumir.
      await refrescarResumen()
    } finally {
      setProcesando(false)
    }
  }

  // El boton Eliminar esta siempre habilitado (ver handleClickEliminar): esta funcion
  // es la que de verdad borra, y solo se llama cuando ya se confirmo que el saldo es 0.
  async function handleEliminar() {
    if (!window.confirm(`Eliminar la meta "${meta.nombre}"?`)) return

    setErrorEliminar(null)
    setEliminando(true)

    try {
      await eliminarMeta(token, meta.id)
      onCambio()
    } catch (err) {
      // El backend sigue siendo quien de verdad protege esto (409 si el saldo no es 0,
      // 503 si no se pudo verificar) -- si por lo que sea el chequeo del frontend de
      // abajo lo dejo pasar, el mensaje real del backend aparece aca igual.
      setErrorEliminar(err instanceof Error ? err.message : 'Error inesperado al eliminar la meta')
      setEliminando(false)
    }
  }

  const saldoConocido = resumen !== null && resumen.calculoDisponible

  // Boton siempre habilitado: en vez de deshabilitarlo con una explicacion fija
  // ensuciando la tarjeta, el clic mismo decide -- si el saldo no es 0 (o no se pudo
  // verificar), no se borra nada, se muestra un aviso transitorio en su lugar.
  function handleClickEliminar() {
    if (!saldoConocido) {
      mostrarAvisoSaldo('No se pudo verificar el saldo todavia, asi que no se puede eliminar.')
      return
    }

    if (resumen!.acumulado !== 0) {
      mostrarAvisoSaldo(
        `Para eliminarla, primero retira todo el saldo (actual: $${formatearMonto(resumen!.acumulado as number)}).`,
      )
      return
    }

    void handleEliminar()
  }

  return (
    <li className="rounded-[20px] border border-border bg-surface p-4 shadow-sm">
      <div className="flex items-start justify-between">
        <div>
          <p className="mt-1 text-lg font-bold text-ink">{meta.nombre}</p>
          {meta.fechaObjetivo && (
            <p className="text-xs text-ink-muted">Objetivo: {formatearFechaObjetivo(meta.fechaObjetivo)}</p>
          )}
        </div>
        <button
          type="button"
          onClick={handleClickEliminar}
          disabled={eliminando}
          className="text-xs text-danger opacity-75 hover:underline hover:opacity-100 disabled:cursor-not-allowed disabled:opacity-40 disabled:hover:no-underline"
        >
          {eliminando ? 'Eliminando...' : 'Eliminar'}
        </button>
      </div>

      {/* Transitorio (se borra solo a los 5s o al abrir otra accion) -- no es un error,
          es una guia para el clic que el usuario acaba de hacer. */}
      {avisoSaldo && (
        <p className="mt-1 rounded-lg border border-warning/30 bg-warning/10 px-3 py-2 text-xs font-medium text-warning">
          {avisoSaldo}
        </p>
      )}

      {errorEliminar && (
        <p className="mt-2 rounded-lg border border-danger/30 bg-danger-soft px-3 py-2 text-xs text-danger">
          {errorEliminar}
        </p>
      )}

      <div className="mt-3">
        {cargando && <p className="text-xs text-ink-muted">Calculando acumulado...</p>}

        {!cargando && noSePudoCalcular && (
          <p className="text-xs text-ink-muted">No se pudo calcular el acumulado en este momento</p>
        )}

        {!cargando && !noSePudoCalcular && resumen && (
          <BarraDeProgreso
            montoObjetivo={meta.montoObjetivo}
            acumulado={resumen.acumulado as number}
            faltante={resumen.faltante as number}
            porcentaje={resumen.porcentaje as number}
            completada={resumen.completada === true}
          />
        )}
      </div>

      <div className="mt-4 flex gap-4 text-xs font-medium">
        <button
          type="button"
          onClick={() => abrir(modo === 'editar' ? 'ninguno' : 'editar')}
          className="text-accent hover:underline"
        >
          Editar
        </button>
        <button
          type="button"
          onClick={() => abrir(modo === 'aportar' ? 'ninguno' : 'aportar')}
          className="text-accent hover:underline"
        >
          Aportar
        </button>
        <button
          type="button"
          onClick={() => abrir(modo === 'retirar' ? 'ninguno' : 'retirar')}
          className="text-accent hover:underline"
        >
          Retirar
        </button>
      </div>

      {modo === 'editar' && (
        <form onSubmit={handleGuardarEdicion} className="mt-3 space-y-2 rounded-xl border border-border p-3">
          {formEditar.error && (
            <p className="rounded-lg border border-danger/30 bg-danger-soft px-3 py-2 text-xs text-danger">
              {formEditar.error}
            </p>
          )}
          <p className="text-xs text-ink-muted">
            Nombre: <span className="font-medium text-ink">{meta.nombre}</span> (no se puede cambiar)
          </p>
          <div>
            <label className="mb-1 block text-xs font-medium text-ink-muted">Monto objetivo</label>
            <input
              type="number"
              min="0.01"
              step="0.01"
              required
              autoFocus
              value={formEditar.valores.montoObjetivo}
              onChange={(event) => formEditar.setCampo('montoObjetivo', event.target.value)}
              className="w-full rounded-lg border border-border bg-bg px-2 py-1 text-sm text-ink outline-none focus:ring-2 focus:ring-accent"
            />
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium text-ink-muted">Fecha objetivo (opcional)</label>
            <input
              type="date"
              value={formEditar.valores.fechaObjetivo}
              onChange={(event) => formEditar.setCampo('fechaObjetivo', event.target.value)}
              className="w-full rounded-lg border border-border bg-bg px-2 py-1 text-sm text-ink outline-none focus:ring-2 focus:ring-accent"
            />
          </div>
          <div className="flex gap-2">
            <button
              type="submit"
              disabled={procesando}
              className="rounded-lg bg-accent px-3 py-1 text-xs font-bold text-accent-ink transition hover:opacity-90 disabled:opacity-50"
            >
              {procesando ? 'Guardando...' : 'Guardar'}
            </button>
            <button type="button" onClick={cerrarFormularios} className="text-xs text-ink-muted hover:underline">
              Cancelar
            </button>
          </div>
        </form>
      )}

      {modo === 'aportar' && (
        <form onSubmit={handleAportar} className="mt-3 space-y-2 rounded-xl border border-border p-3">
          {formAporte.error && (
            <p className="rounded-lg border border-danger/30 bg-danger-soft px-3 py-2 text-xs text-danger">
              {formAporte.error}
            </p>
          )}
          <div>
            <label className="mb-1 block text-xs font-medium text-ink-muted">Monto a aportar</label>
            <input
              type="number"
              min="0.01"
              step="0.01"
              required
              autoFocus
              value={formAporte.valores.monto}
              onChange={(event) => formAporte.setCampo('monto', event.target.value)}
              className="w-full rounded-lg border border-border bg-bg px-2 py-1 text-sm text-ink outline-none focus:ring-2 focus:ring-accent"
            />
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium text-ink-muted">Descripcion (opcional)</label>
            <input
              type="text"
              value={formAporte.valores.descripcion}
              onChange={(event) => formAporte.setCampo('descripcion', event.target.value)}
              className="w-full rounded-lg border border-border bg-bg px-2 py-1 text-sm text-ink outline-none focus:ring-2 focus:ring-accent"
            />
          </div>
          <div className="flex gap-2">
            <button
              type="submit"
              disabled={procesando}
              className="rounded-lg bg-accent px-3 py-1 text-xs font-bold text-accent-ink transition hover:opacity-90 disabled:opacity-50"
            >
              {procesando ? 'Guardando...' : 'Aportar'}
            </button>
            <button type="button" onClick={cerrarFormularios} className="text-xs text-ink-muted hover:underline">
              Cancelar
            </button>
          </div>
        </form>
      )}

      {modo === 'retirar' && (
        <form onSubmit={handleRetirar} className="mt-3 space-y-2 rounded-xl border border-border p-3">
          {formRetiro.error && (
            <p className="rounded-lg border border-danger/30 bg-danger-soft px-3 py-2 text-xs text-danger">
              {formRetiro.error}
            </p>
          )}
          <div>
            <label className="mb-1 block text-xs font-medium text-ink-muted">Monto a retirar</label>
            <div className="flex gap-2">
              <input
                type="number"
                min="0.01"
                step="0.01"
                required
                autoFocus
                value={formRetiro.valores.monto}
                onChange={(event) => formRetiro.setCampo('monto', event.target.value)}
                className="w-full rounded-lg border border-border bg-bg px-2 py-1 text-sm text-ink outline-none focus:ring-2 focus:ring-accent"
              />
              <button
                type="button"
                disabled={!saldoConocido || !resumen!.acumulado}
                onClick={() => formRetiro.setCampo('monto', String(resumen!.acumulado))}
                className="shrink-0 whitespace-nowrap rounded-lg border border-border px-2 py-1 text-xs text-ink-muted transition hover:border-accent/40 hover:text-accent disabled:cursor-not-allowed disabled:opacity-40"
              >
                Retirar todo
              </button>
            </div>
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium text-ink-muted">Descripcion (opcional)</label>
            <input
              type="text"
              value={formRetiro.valores.descripcion}
              onChange={(event) => formRetiro.setCampo('descripcion', event.target.value)}
              className="w-full rounded-lg border border-border bg-bg px-2 py-1 text-sm text-ink outline-none focus:ring-2 focus:ring-accent"
            />
          </div>
          <div className="flex gap-2">
            <button
              type="submit"
              disabled={procesando}
              className="rounded-lg bg-accent px-3 py-1 text-xs font-bold text-accent-ink transition hover:opacity-90 disabled:opacity-50"
            >
              {procesando ? 'Procesando...' : 'Retirar'}
            </button>
            <button type="button" onClick={cerrarFormularios} className="text-xs text-ink-muted hover:underline">
              Cancelar
            </button>
          </div>
        </form>
      )}
    </li>
  )
}

function BarraDeProgreso({
  montoObjetivo,
  acumulado,
  faltante,
  porcentaje,
  completada,
}: {
  montoObjetivo: number
  acumulado: number
  faltante: number
  porcentaje: number
  completada: boolean
}) {
  // El ancho visual de la barra se topa en 100% (no hay forma sensata de "desbordar" un
  // contenedor), pero el numero de porcentaje mostrado es el real, sin topar -- asi se ve
  // que la meta esta sobrecumplida en vez de solo "llena".
  const anchoVisual = Math.min(porcentaje, 100)

  return (
    <div>
      <div className="h-2 w-full overflow-hidden rounded-full bg-track">
        <div className="h-full rounded-full bg-accent" style={{ width: `${anchoVisual}%` }} />
      </div>

      <p className="mt-2 text-sm text-ink-muted">
        Acumulado ${formatearMonto(acumulado)} de ${formatearMonto(montoObjetivo)} ({porcentaje.toFixed(0)}%)
      </p>

      {completada ? (
        <p className="text-sm font-bold text-accent">¡Meta cumplida!</p>
      ) : (
        <p className="text-sm font-bold text-ink">Falta ${formatearMonto(faltante)}</p>
      )}
    </div>
  )
}
