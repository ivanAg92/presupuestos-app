import { useCallback, useEffect, useState, type FormEvent } from 'react'
import { useAuth } from '../context/AuthContext'
import {
  crearPresupuesto,
  listarPresupuestos,
  type Periodicidad,
  type PresupuestoRequest,
  type PresupuestoResponse,
} from '../api/presupuestosApi'
import { PresupuestoCard } from '../components/PresupuestoCard'

const NOMBRES_MES = [
  'Enero', 'Febrero', 'Marzo', 'Abril', 'Mayo', 'Junio',
  'Julio', 'Agosto', 'Septiembre', 'Octubre', 'Noviembre', 'Diciembre',
]

const ahora = new Date()

export function DashboardPage() {
  const { token } = useAuth()

  const [presupuestos, setPresupuestos] = useState<PresupuestoResponse[]>([])
  const [cargandoLista, setCargandoLista] = useState(true)
  const [errorLista, setErrorLista] = useState<string | null>(null)

  const [mostrarFormulario, setMostrarFormulario] = useState(false)
  const [nombreCategoria, setNombreCategoria] = useState('')
  const [montoLimiteMensual, setMontoLimiteMensual] = useState('')

  // periodicidad decide que bloque de campos se renderiza mas abajo (MENSUAL reutiliza
  // mes/anio, QUINCENAL les suma quincena, PERSONALIZADO los reemplaza por dos fechas).
  // Los tres estados de campos conviven aca aunque solo uno este visible a la vez: es
  // mas simple que "resetear" los otros dos al cambiar de periodicidad, y no hay ningun
  // problema en que queden con un valor viejo mientras estan desmontados -- construirPayload
  // solo lee los que corresponden a la periodicidad actual.
  const [periodicidad, setPeriodicidad] = useState<Periodicidad>('MENSUAL')
  const [mes, setMes] = useState(String(ahora.getMonth() + 1))
  const [anio, setAnio] = useState(String(ahora.getFullYear()))
  const [quincena, setQuincena] = useState('1')
  const [fechaInicio, setFechaInicio] = useState('')
  const [fechaFin, setFechaFin] = useState('')

  const [errorFormulario, setErrorFormulario] = useState<string | null>(null)
  const [creando, setCreando] = useState(false)

  const cargarPresupuestos = useCallback(async () => {
    if (!token) return

    setCargandoLista(true)
    setErrorLista(null)
    try {
      const datos = await listarPresupuestos(token)
      setPresupuestos(datos)
    } catch (err) {
      setErrorLista(
        err instanceof Error ? err.message : 'Error inesperado al cargar los presupuestos',
      )
    } finally {
      setCargandoLista(false)
    }
  }, [token])

  useEffect(() => {
    void cargarPresupuestos()
  }, [cargarPresupuestos])

  // Mismo criterio que el backend (ver PresupuestoService.calcularRango): que campos
  // son obligatorios depende de la periodicidad elegida. Los que no aplican se omiten
  // del objeto (no se mandan como "" o 0) para que Jackson los reciba como null y las
  // validaciones @Min/@Max del backend no se disparen sobre un campo irrelevante.
  function construirPayload(): PresupuestoRequest {
    const base = { nombreCategoria, montoLimiteMensual: Number(montoLimiteMensual), periodicidad }

    if (periodicidad === 'MENSUAL') {
      return { ...base, mes: Number(mes), anio: Number(anio) }
    }
    if (periodicidad === 'QUINCENAL') {
      return { ...base, mes: Number(mes), anio: Number(anio), quincena: Number(quincena) }
    }
    return { ...base, fechaInicio, fechaFin }
  }

  function reiniciarFormulario() {
    setNombreCategoria('')
    setMontoLimiteMensual('')
    setPeriodicidad('MENSUAL')
    setMes(String(ahora.getMonth() + 1))
    setAnio(String(ahora.getFullYear()))
    setQuincena('1')
    setFechaInicio('')
    setFechaFin('')
  }

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    if (!token) return

    setErrorFormulario(null)
    setCreando(true)

    try {
      await crearPresupuesto(token, construirPayload())
      reiniciarFormulario()
      setMostrarFormulario(false)
      await cargarPresupuestos()
    } catch (err) {
      // Ej: 409 "Ya existe un presupuesto para la categoria 'X' que se superpone con el
      // periodo ..." o 400 "Para periodicidad QUINCENAL, mes, anio y quincena son
      // obligatorios" -- tal cual vienen del backend, via ApiError.message.
      setErrorFormulario(
        err instanceof Error ? err.message : 'Error inesperado al crear el presupuesto',
      )
    } finally {
      setCreando(false)
    }
  }

  return (
    <div className="mx-auto max-w-3xl">
      <header className="mb-6">
        <p className="text-xs font-bold uppercase tracking-wider text-accent">Presupuestos</p>
        <h1 className="mt-1 text-2xl font-bold text-ink">Mis presupuestos</h1>
        <p className="mt-1 text-sm text-ink-muted">
          {NOMBRES_MES[ahora.getMonth()]} {ahora.getFullYear()}
        </p>
      </header>

      <div className="mb-6">
        <button
          type="button"
          onClick={() => setMostrarFormulario((valor) => !valor)}
          className="rounded-xl bg-accent px-4 py-2 text-sm font-bold text-accent-ink transition hover:opacity-90"
        >
          {mostrarFormulario ? 'Cancelar' : '+ Nuevo presupuesto'}
        </button>
      </div>

      {mostrarFormulario && (
        <form
          onSubmit={handleSubmit}
          className="mb-6 space-y-4 rounded-[20px] border border-border bg-surface p-6 shadow-sm"
        >
          {errorFormulario && (
            <p className="rounded-xl border border-danger/30 bg-danger-soft px-3 py-2 text-sm text-danger">
              {errorFormulario}
            </p>
          )}

          <div>
            <label htmlFor="nombreCategoria" className="mb-1 block text-sm font-medium text-ink-muted">
              Categoria
            </label>
            <input
              id="nombreCategoria"
              type="text"
              required
              value={nombreCategoria}
              onChange={(event) => setNombreCategoria(event.target.value)}
              className="w-full rounded-xl border border-border bg-bg px-3 py-2 text-sm text-ink outline-none focus:ring-2 focus:ring-accent"
            />
          </div>

          <div>
            <label htmlFor="montoLimiteMensual" className="mb-1 block text-sm font-medium text-ink-muted">
              Monto limite mensual
            </label>
            <input
              id="montoLimiteMensual"
              type="number"
              min="0.01"
              step="0.01"
              required
              value={montoLimiteMensual}
              onChange={(event) => setMontoLimiteMensual(event.target.value)}
              className="w-full rounded-xl border border-border bg-bg px-3 py-2 text-sm text-ink outline-none focus:ring-2 focus:ring-accent"
            />
          </div>

          <div>
            <label htmlFor="periodicidad" className="mb-1 block text-sm font-medium text-ink-muted">
              Periodicidad
            </label>
            <select
              id="periodicidad"
              required
              value={periodicidad}
              onChange={(event) => setPeriodicidad(event.target.value as Periodicidad)}
              className="w-full rounded-xl border border-border bg-bg px-3 py-2 text-sm text-ink outline-none focus:ring-2 focus:ring-accent"
            >
              <option value="MENSUAL">Mensual</option>
              <option value="QUINCENAL">Quincenal</option>
              <option value="PERSONALIZADO">Personalizado (rango de fechas)</option>
            </select>
          </div>

          {(periodicidad === 'MENSUAL' || periodicidad === 'QUINCENAL') && (
            <div className="grid grid-cols-2 gap-4">
              <div>
                <label htmlFor="mes" className="mb-1 block text-sm font-medium text-ink-muted">
                  Mes
                </label>
                <select
                  id="mes"
                  required
                  value={mes}
                  onChange={(event) => setMes(event.target.value)}
                  className="w-full rounded-xl border border-border bg-bg px-3 py-2 text-sm text-ink outline-none focus:ring-2 focus:ring-accent"
                >
                  {NOMBRES_MES.map((nombre, indice) => (
                    <option key={nombre} value={indice + 1}>
                      {nombre}
                    </option>
                  ))}
                </select>
              </div>

              <div>
                <label htmlFor="anio" className="mb-1 block text-sm font-medium text-ink-muted">
                  Anio
                </label>
                <input
                  id="anio"
                  type="number"
                  min="2000"
                  required
                  value={anio}
                  onChange={(event) => setAnio(event.target.value)}
                  className="w-full rounded-xl border border-border bg-bg px-3 py-2 text-sm text-ink outline-none focus:ring-2 focus:ring-accent"
                />
              </div>
            </div>
          )}

          {periodicidad === 'QUINCENAL' && (
            <div>
              <label htmlFor="quincena" className="mb-1 block text-sm font-medium text-ink-muted">
                Quincena
              </label>
              <select
                id="quincena"
                required
                value={quincena}
                onChange={(event) => setQuincena(event.target.value)}
                className="w-full rounded-xl border border-border bg-bg px-3 py-2 text-sm text-ink outline-none focus:ring-2 focus:ring-accent"
              >
                <option value="1">1ª quincena (dias 1 al 15)</option>
                <option value="2">2ª quincena (dia 16 al ultimo)</option>
              </select>
            </div>
          )}

          {periodicidad === 'PERSONALIZADO' && (
            <div className="grid grid-cols-2 gap-4">
              <div>
                <label htmlFor="fechaInicio" className="mb-1 block text-sm font-medium text-ink-muted">
                  Desde
                </label>
                <input
                  id="fechaInicio"
                  type="date"
                  required
                  value={fechaInicio}
                  onChange={(event) => setFechaInicio(event.target.value)}
                  className="w-full rounded-xl border border-border bg-bg px-3 py-2 text-sm text-ink outline-none focus:ring-2 focus:ring-accent"
                />
              </div>

              <div>
                <label htmlFor="fechaFin" className="mb-1 block text-sm font-medium text-ink-muted">
                  Hasta
                </label>
                <input
                  id="fechaFin"
                  type="date"
                  required
                  value={fechaFin}
                  onChange={(event) => setFechaFin(event.target.value)}
                  className="w-full rounded-xl border border-border bg-bg px-3 py-2 text-sm text-ink outline-none focus:ring-2 focus:ring-accent"
                />
              </div>
            </div>
          )}

          <button
            type="submit"
            disabled={creando}
            className="w-full rounded-xl bg-accent py-2 text-sm font-bold text-accent-ink transition hover:opacity-90 disabled:opacity-50"
          >
            {creando ? 'Guardando...' : 'Guardar presupuesto'}
          </button>
        </form>
      )}

      {cargandoLista && <p className="text-sm text-ink-muted">Cargando presupuestos...</p>}

      {errorLista && (
        <p className="rounded-xl border border-danger/30 bg-danger-soft px-3 py-2 text-sm text-danger">
          {errorLista}
        </p>
      )}

      {!cargandoLista && !errorLista && presupuestos.length === 0 && (
        <p className="rounded-[20px] border border-border bg-surface px-4 py-6 text-center text-sm text-ink-muted">
          Todavia no tenes presupuestos. Crea el primero con el boton de arriba.
        </p>
      )}

      {!cargandoLista && !errorLista && presupuestos.length > 0 && (
        <ul className="grid gap-4 sm:grid-cols-2">
          {presupuestos.map((presupuesto) => (
            <PresupuestoCard
              key={presupuesto.id}
              presupuesto={presupuesto}
              token={token as string}
              onCambio={cargarPresupuestos}
            />
          ))}
        </ul>
      )}
    </div>
  )
}
