import { useCallback, useEffect, useState, type FormEvent } from 'react'
import { useAuth } from '../context/AuthContext'
import { crearPresupuesto, listarPresupuestos, type PresupuestoResponse } from '../api/presupuestosApi'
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
  const [mes, setMes] = useState(String(ahora.getMonth() + 1))
  const [anio, setAnio] = useState(String(ahora.getFullYear()))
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

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    if (!token) return

    setErrorFormulario(null)
    setCreando(true)

    try {
      await crearPresupuesto(token, {
        nombreCategoria,
        montoLimiteMensual: Number(montoLimiteMensual),
        mes: Number(mes),
        anio: Number(anio),
      })
      setNombreCategoria('')
      setMontoLimiteMensual('')
      setMostrarFormulario(false)
      await cargarPresupuestos()
    } catch (err) {
      // Ej: 409 "Ya existe un presupuesto para la categoria 'X' en 9/2026" tal cual viene del backend.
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
