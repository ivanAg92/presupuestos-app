import { useEffect, useState, type FormEvent } from 'react'
import {
  actualizarMontoPresupuesto,
  eliminarPresupuesto,
  obtenerResumen,
  type PresupuestoResponse,
  type ResumenPresupuestoResponse,
} from '../api/presupuestosApi'
import { capitalizar, MESES_ABREV, parsearFechaLocal } from '../utils/fecha'
import { useFormularioConError } from '../hooks/useFormularioConError'

function formatearMonto(monto: number): string {
  return monto.toLocaleString('es-AR', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

/**
 * MENSUAL usa mes/anio directo (fechaInicio/fechaFin existen igual, pero mes/anio son
 * mas directos y ya vienen listos). QUINCENAL y PERSONALIZADO no tienen mes/anio (son
 * null en la respuesta), asi que se derivan de fechaInicio/fechaFin.
 *
 * Para QUINCENAL, el backend no devuelve "que numero de quincena fue" -- se infiere del
 * dia de fechaInicio: la quincena 1 siempre arranca el dia 1, la 2 siempre el dia 16
 * (ver CalculadoraPeriodo.calcularRangoQuincenal en el backend).
 */
function formatearPeriodo(presupuesto: PresupuestoResponse): string {
  const { periodicidad, fechaInicio, fechaFin, mes, anio } = presupuesto

  if (periodicidad === 'MENSUAL' && mes !== null && anio !== null) {
    return `${capitalizar(MESES_ABREV[mes - 1])} ${anio}`
  }

  const inicio = parsearFechaLocal(fechaInicio)
  const fin = parsearFechaLocal(fechaFin)

  if (periodicidad === 'QUINCENAL') {
    const numeroQuincena = inicio.dia === 1 ? 1 : 2
    return `${numeroQuincena}ª quincena ${MESES_ABREV[inicio.mes - 1]} ${inicio.anio}`
  }

  // PERSONALIZADO: el formato se acorta cuando inicio y fin comparten mes/anio.
  if (inicio.mes === fin.mes && inicio.anio === fin.anio) {
    return `${inicio.dia}–${fin.dia} ${MESES_ABREV[fin.mes - 1]} ${fin.anio}`
  }
  if (inicio.anio === fin.anio) {
    return `${inicio.dia} ${MESES_ABREV[inicio.mes - 1]} – ${fin.dia} ${MESES_ABREV[fin.mes - 1]} ${fin.anio}`
  }
  return `${inicio.dia} ${MESES_ABREV[inicio.mes - 1]} ${inicio.anio} – ${fin.dia} ${MESES_ABREV[fin.mes - 1]} ${fin.anio}`
}

interface Props {
  presupuesto: PresupuestoResponse
  token: string
  onCambio: () => void
}

export function PresupuestoCard({ presupuesto, token, onCambio }: Props) {
  const [resumen, setResumen] = useState<ResumenPresupuestoResponse | null>(null)
  const [cargando, setCargando] = useState(true)
  const [errorResumen, setErrorResumen] = useState(false)

  const [editandoMonto, setEditandoMonto] = useState(false)
  // El error de este formulario vive junto al campo (useFormularioConError): se borra
  // solo si el usuario toca el input o cancela/reabre. El de eliminar es independiente
  // -- eliminar no tiene campos que "tocar" para que tenga sentido borrarlo asi, asi
  // que sigue siendo un useState aparte.
  const formMonto = useFormularioConError({ monto: String(presupuesto.montoLimiteMensual) })
  const [guardandoMonto, setGuardandoMonto] = useState(false)
  const [errorEliminar, setErrorEliminar] = useState<string | null>(null)
  const [eliminando, setEliminando] = useState(false)

  // Una peticion por tarjeta, independiente de las demas: si esta falla o tarda,
  // no afecta al resto (cada PresupuestoCard tiene su propio efecto y estado).
  useEffect(() => {
    let cancelado = false

    setCargando(true)
    setErrorResumen(false)

    obtenerResumen(token, presupuesto.id)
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
  }, [token, presupuesto.id])

  const noSePudoCalcular = errorResumen || (resumen !== null && !resumen.calculoDisponible)

  async function handleGuardarMonto(event: FormEvent) {
    event.preventDefault()
    formMonto.setError(null)
    setGuardandoMonto(true)

    try {
      await actualizarMontoPresupuesto(token, presupuesto.id, Number(formMonto.valores.monto))
      setEditandoMonto(false)
      onCambio()
    } catch (err) {
      formMonto.setError(err instanceof Error ? err.message : 'Error inesperado al actualizar el limite')
    } finally {
      setGuardandoMonto(false)
    }
  }

  // Siempre parte del valor REAL actual (no de un snapshot viejo del primer render):
  // importa sobre todo al cancelar, para "deshacer" al valor que esta de verdad guardado
  // y no a uno que pudo quedar desactualizado si esta tarjeta ya se edito antes.
  function abrirEdicionMonto() {
    formMonto.reset({ monto: String(presupuesto.montoLimiteMensual) })
    setEditandoMonto(true)
  }

  function cancelarEdicionMonto() {
    setEditandoMonto(false)
    formMonto.reset({ monto: String(presupuesto.montoLimiteMensual) })
  }

  async function handleEliminar() {
    if (!window.confirm(`Eliminar el presupuesto de "${presupuesto.nombreCategoria}"?`)) return

    setErrorEliminar(null)
    setEliminando(true)

    try {
      await eliminarPresupuesto(token, presupuesto.id)
      onCambio()
    } catch (err) {
      setErrorEliminar(
        err instanceof Error ? err.message : 'Error inesperado al eliminar el presupuesto',
      )
      setEliminando(false)
    }
  }

  return (
    <li className="rounded-[20px] border border-border bg-surface p-4 shadow-sm">
      <div className="flex items-start justify-between">
        <div>
          {/* El periodo va como badge junto al nombre, no como texto chico aparte: es
              el dato que mas importa entender de un vistazo (justo lo que no se noto a
              tiempo en el bug real: un presupuesto en la quincena equivocada). */}
          <p className="flex flex-wrap items-center gap-2 text-lg font-bold text-ink">
            {presupuesto.nombreCategoria}
            <span className="rounded-full bg-accent-soft px-2 py-0.5 text-xs font-bold text-accent">
              {formatearPeriodo(presupuesto)}
            </span>
          </p>
        </div>
        <button
          type="button"
          onClick={handleEliminar}
          disabled={eliminando}
          className="text-xs text-danger opacity-75 hover:underline hover:opacity-100 disabled:opacity-50"
        >
          {eliminando ? 'Eliminando...' : 'Eliminar'}
        </button>
      </div>

      {errorEliminar && (
        <p className="mt-2 rounded-lg border border-danger/30 bg-danger-soft px-3 py-2 text-xs text-danger">
          {errorEliminar}
        </p>
      )}

      {editandoMonto ? (
        <form onSubmit={handleGuardarMonto} className="mt-2 space-y-2">
          {formMonto.error && (
            <p className="rounded-lg border border-danger/30 bg-danger-soft px-3 py-2 text-xs text-danger">
              {formMonto.error}
            </p>
          )}
          <div className="flex items-center gap-2">
            <input
              type="number"
              min="0.01"
              step="0.01"
              required
              autoFocus
              value={formMonto.valores.monto}
              onChange={(event) => formMonto.setCampo('monto', event.target.value)}
              className="w-28 rounded-lg border border-border bg-bg px-2 py-1 text-sm text-ink outline-none focus:ring-2 focus:ring-accent"
            />
            <button
              type="submit"
              disabled={guardandoMonto}
              className="rounded-lg bg-accent px-2 py-1 text-xs font-bold text-accent-ink transition hover:opacity-90 disabled:opacity-50"
            >
              {guardandoMonto ? 'Guardando...' : 'Guardar'}
            </button>
            <button type="button" onClick={cancelarEdicionMonto} className="text-xs text-ink-muted hover:underline">
              Cancelar
            </button>
          </div>
        </form>
      ) : (
        <p className="mt-2 text-sm text-ink-muted">
          Limite mensual:{' '}
          <span className="font-medium text-ink">
            ${formatearMonto(presupuesto.montoLimiteMensual)}
          </span>{' '}
          <button type="button" onClick={abrirEdicionMonto} className="text-xs text-accent hover:underline">
            Editar
          </button>
        </p>
      )}

      <div className="mt-4">
        {cargando && <p className="text-xs text-ink-muted">Calculando gasto...</p>}

        {!cargando && noSePudoCalcular && (
          <p className="text-xs text-ink-muted">No se pudo calcular el gasto en este momento</p>
        )}

        {!cargando && !noSePudoCalcular && resumen && (
          <BarraDeGasto
            montoLimiteMensual={presupuesto.montoLimiteMensual}
            totalGastado={resumen.totalGastado ?? 0}
            disponible={resumen.disponible ?? 0}
            excedido={resumen.excedido === true}
          />
        )}
      </div>
    </li>
  )
}

function BarraDeGasto({
  montoLimiteMensual,
  totalGastado,
  disponible,
  excedido,
}: {
  montoLimiteMensual: number
  totalGastado: number
  disponible: number
  excedido: boolean
}) {
  const porcentaje =
    montoLimiteMensual > 0 ? Math.min((totalGastado / montoLimiteMensual) * 100, 100) : 0

  // Tres estados visuales: verde (normal), ambar (cerca del limite, >=90%), rojo (excedido).
  const cercaDelLimite = !excedido && porcentaje >= 90
  const colorBarra = excedido ? 'bg-danger' : cercaDelLimite ? 'bg-warning' : 'bg-accent'
  const colorTexto = excedido ? 'text-danger' : cercaDelLimite ? 'text-warning' : 'text-accent'

  return (
    <div>
      <div className="h-2 w-full overflow-hidden rounded-full bg-track">
        <div className={`h-full rounded-full ${colorBarra}`} style={{ width: `${porcentaje}%` }} />
      </div>

      <p className="mt-2 text-sm text-ink-muted">
        Gastado ${formatearMonto(totalGastado)} de ${formatearMonto(montoLimiteMensual)}
      </p>

      {excedido ? (
        <p className="text-sm font-bold text-danger">
          Excedido por ${formatearMonto(Math.abs(disponible))}
        </p>
      ) : (
        <p className={`text-sm font-bold ${colorTexto}`}>Disponible: ${formatearMonto(disponible)}</p>
      )}
    </div>
  )
}
