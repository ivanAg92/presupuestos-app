import { useEffect, useState, type FormEvent } from 'react'
import {
  actualizarMontoPresupuesto,
  eliminarPresupuesto,
  obtenerResumen,
  type PresupuestoResponse,
  type ResumenPresupuestoResponse,
} from '../api/presupuestosApi'

const NOMBRES_MES = [
  'Enero', 'Febrero', 'Marzo', 'Abril', 'Mayo', 'Junio',
  'Julio', 'Agosto', 'Septiembre', 'Octubre', 'Noviembre', 'Diciembre',
]

function formatearMonto(monto: number): string {
  return monto.toLocaleString('es-AR', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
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
  const [nuevoMonto, setNuevoMonto] = useState(String(presupuesto.montoLimiteMensual))
  const [guardandoMonto, setGuardandoMonto] = useState(false)
  const [errorAccion, setErrorAccion] = useState<string | null>(null)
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
    setErrorAccion(null)
    setGuardandoMonto(true)

    try {
      await actualizarMontoPresupuesto(token, presupuesto.id, Number(nuevoMonto))
      setEditandoMonto(false)
      onCambio()
    } catch (err) {
      setErrorAccion(
        err instanceof Error ? err.message : 'Error inesperado al actualizar el limite',
      )
    } finally {
      setGuardandoMonto(false)
    }
  }

  async function handleEliminar() {
    if (!window.confirm(`Eliminar el presupuesto de "${presupuesto.nombreCategoria}"?`)) return

    setErrorAccion(null)
    setEliminando(true)

    try {
      await eliminarPresupuesto(token, presupuesto.id)
      onCambio()
    } catch (err) {
      setErrorAccion(
        err instanceof Error ? err.message : 'Error inesperado al eliminar el presupuesto',
      )
      setEliminando(false)
    }
  }

  return (
    <li className="rounded-[20px] border border-border bg-surface p-4 shadow-sm">
      <div className="flex items-start justify-between">
        <div>
          <p className="text-xs text-ink-muted">
            {NOMBRES_MES[presupuesto.mes - 1]} {presupuesto.anio}
          </p>
          <p className="mt-1 text-lg font-bold text-ink">{presupuesto.nombreCategoria}</p>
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

      {errorAccion && (
        <p className="mt-2 rounded-lg border border-danger/30 bg-danger-soft px-3 py-2 text-xs text-danger">
          {errorAccion}
        </p>
      )}

      {editandoMonto ? (
        <form onSubmit={handleGuardarMonto} className="mt-2 flex items-center gap-2">
          <input
            type="number"
            min="0.01"
            step="0.01"
            required
            autoFocus
            value={nuevoMonto}
            onChange={(event) => setNuevoMonto(event.target.value)}
            className="w-28 rounded-lg border border-border bg-bg px-2 py-1 text-sm text-ink outline-none focus:ring-2 focus:ring-accent"
          />
          <button
            type="submit"
            disabled={guardandoMonto}
            className="rounded-lg bg-accent px-2 py-1 text-xs font-bold text-accent-ink transition hover:opacity-90 disabled:opacity-50"
          >
            {guardandoMonto ? 'Guardando...' : 'Guardar'}
          </button>
          <button
            type="button"
            onClick={() => {
              setEditandoMonto(false)
              setNuevoMonto(String(presupuesto.montoLimiteMensual))
            }}
            className="text-xs text-ink-muted hover:underline"
          >
            Cancelar
          </button>
        </form>
      ) : (
        <p className="mt-2 text-sm text-ink-muted">
          Limite mensual:{' '}
          <span className="font-medium text-ink">
            ${formatearMonto(presupuesto.montoLimiteMensual)}
          </span>{' '}
          <button
            type="button"
            onClick={() => setEditandoMonto(true)}
            className="text-xs text-accent hover:underline"
          >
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
