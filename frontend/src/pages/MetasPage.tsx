import { useCallback, useEffect, useState, type FormEvent } from 'react'
import { useAuth } from '../context/AuthContext'
import { crearMeta, listarMetas, type MetaAhorroResponse } from '../api/metasApi'
import { MetaCard } from '../components/MetaCard'
import { useFormularioConError } from '../hooks/useFormularioConError'

const VALORES_INICIALES = {
  nombre: '',
  montoObjetivo: '',
  fechaObjetivo: '',
}

export function MetasPage() {
  const { token } = useAuth()

  const [metas, setMetas] = useState<MetaAhorroResponse[]>([])
  const [cargandoLista, setCargandoLista] = useState(true)
  const [errorLista, setErrorLista] = useState<string | null>(null)

  const [mostrarFormulario, setMostrarFormulario] = useState(false)
  const [creando, setCreando] = useState(false)
  const form = useFormularioConError(VALORES_INICIALES)

  const cargarMetas = useCallback(async () => {
    if (!token) return

    setCargandoLista(true)
    setErrorLista(null)
    try {
      const datos = await listarMetas(token)
      setMetas(datos)
    } catch (err) {
      setErrorLista(err instanceof Error ? err.message : 'Error inesperado al cargar las metas')
    } finally {
      setCargandoLista(false)
    }
  }, [token])

  useEffect(() => {
    void cargarMetas()
  }, [cargarMetas])

  function alternarFormulario() {
    setMostrarFormulario((valor) => !valor)
    form.reset()
  }

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    if (!token) return

    form.setError(null)
    setCreando(true)

    try {
      await crearMeta(token, {
        nombre: form.valores.nombre,
        montoObjetivo: Number(form.valores.montoObjetivo),
        fechaObjetivo: form.valores.fechaObjetivo || undefined,
      })
      form.reset()
      setMostrarFormulario(false)
      await cargarMetas()
    } catch (err) {
      // Ej: 409 "Ya existe una meta de ahorro llamada 'X'" o "Ya existe un presupuesto
      // con la categoria 'X'; no se puede usar el mismo nombre para una meta de ahorro".
      form.setError(err instanceof Error ? err.message : 'Error inesperado al crear la meta')
    } finally {
      setCreando(false)
    }
  }

  const { nombre, montoObjetivo, fechaObjetivo } = form.valores

  return (
    <div className="mx-auto max-w-3xl">
      <header className="mb-6">
        <p className="text-xs font-bold uppercase tracking-wider text-accent">Metas de ahorro</p>
        <h1 className="mt-1 text-2xl font-bold text-ink">Mis metas</h1>
      </header>

      <div className="mb-6">
        <button
          type="button"
          onClick={alternarFormulario}
          className="rounded-xl bg-accent px-4 py-2 text-sm font-bold text-accent-ink transition hover:opacity-90"
        >
          {mostrarFormulario ? 'Cancelar' : '+ Nueva meta'}
        </button>
      </div>

      {mostrarFormulario && (
        <form
          onSubmit={handleSubmit}
          className="mb-6 space-y-4 rounded-[20px] border border-border bg-surface p-6 shadow-sm"
        >
          {form.error && (
            <p className="rounded-xl border border-danger/30 bg-danger-soft px-3 py-2 text-sm text-danger">
              {form.error}
            </p>
          )}

          <div>
            <label htmlFor="nombre" className="mb-1 block text-sm font-medium text-ink-muted">
              Nombre
            </label>
            <input
              id="nombre"
              type="text"
              required
              value={nombre}
              onChange={(event) => form.setCampo('nombre', event.target.value)}
              className="w-full rounded-xl border border-border bg-bg px-3 py-2 text-sm text-ink outline-none focus:ring-2 focus:ring-accent"
            />
            <p className="mt-1 text-xs text-ink-muted">No se puede cambiar despues de creada.</p>
          </div>

          <div>
            <label htmlFor="montoObjetivo" className="mb-1 block text-sm font-medium text-ink-muted">
              Monto objetivo
            </label>
            <input
              id="montoObjetivo"
              type="number"
              min="0.01"
              step="0.01"
              required
              value={montoObjetivo}
              onChange={(event) => form.setCampo('montoObjetivo', event.target.value)}
              className="w-full rounded-xl border border-border bg-bg px-3 py-2 text-sm text-ink outline-none focus:ring-2 focus:ring-accent"
            />
          </div>

          <div>
            <label htmlFor="fechaObjetivo" className="mb-1 block text-sm font-medium text-ink-muted">
              Fecha objetivo (opcional)
            </label>
            <input
              id="fechaObjetivo"
              type="date"
              value={fechaObjetivo}
              onChange={(event) => form.setCampo('fechaObjetivo', event.target.value)}
              className="w-full rounded-xl border border-border bg-bg px-3 py-2 text-sm text-ink outline-none focus:ring-2 focus:ring-accent"
            />
          </div>

          <button
            type="submit"
            disabled={creando}
            className="w-full rounded-xl bg-accent py-2 text-sm font-bold text-accent-ink transition hover:opacity-90 disabled:opacity-50"
          >
            {creando ? 'Guardando...' : 'Guardar meta'}
          </button>
        </form>
      )}

      {cargandoLista && <p className="text-sm text-ink-muted">Cargando metas...</p>}

      {errorLista && (
        <p className="rounded-xl border border-danger/30 bg-danger-soft px-3 py-2 text-sm text-danger">
          {errorLista}
        </p>
      )}

      {!cargandoLista && !errorLista && metas.length === 0 && (
        <p className="rounded-[20px] border border-border bg-surface px-4 py-6 text-center text-sm text-ink-muted">
          Todavia no tenes metas de ahorro. Crea la primera con el boton de arriba.
        </p>
      )}

      {!cargandoLista && !errorLista && metas.length > 0 && (
        <ul className="grid gap-4 sm:grid-cols-2">
          {metas.map((meta) => (
            <MetaCard key={meta.id} meta={meta} token={token as string} onCambio={cargarMetas} />
          ))}
        </ul>
      )}
    </div>
  )
}
