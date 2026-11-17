import { useEffect, useState, type FormEvent } from 'react'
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
    setModo(nuevoModo)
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

  async function handleEliminar() {
    if (!window.confirm(`Eliminar la meta "${meta.nombre}"?`)) return

    setErrorEliminar(null)
    setEliminando(true)

    try {
      await eliminarMeta(token, meta.id)
      onCambio()
    } catch (err) {
      setErrorEliminar(err instanceof Error ? err.message : 'Error inesperado al eliminar la meta')
      setEliminando(false)
    }
  }

  const saldoConocido = resumen !== null && resumen.calculoDisponible
  const saldoCero = saldoConocido && resumen!.acumulado === 0
  const puedeEliminar = saldoConocido && saldoCero && modo === 'ninguno'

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
          onClick={handleEliminar}
          disabled={!puedeEliminar || eliminando}
          className="text-xs text-danger opacity-75 hover:underline hover:opacity-100 disabled:cursor-not-allowed disabled:opacity-40 disabled:hover:no-underline"
        >
          {eliminando ? 'Eliminando...' : 'Eliminar'}
        </button>
      </div>

      {/* Texto SIEMPRE visible (no solo title/tooltip) explicando por que el boton de
          arriba esta deshabilitado -- un tooltip no se ve en mobile ni mientras el
          boton esta disabled en algunos navegadores. */}
      {!puedeEliminar && modo === 'ninguno' && (
        <p className="mt-1 text-xs font-medium text-warning">
          {!saldoConocido
            ? 'No se pudo verificar el saldo todavia, asi que no se puede eliminar.'
            : `Para eliminarla, primero retira todo el saldo (actual: $${formatearMonto(resumen!.acumulado as number)}).`}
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
