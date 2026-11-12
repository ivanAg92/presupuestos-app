import { useCallback, useEffect, useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { listarPresupuestos } from '../api/presupuestosApi'
import { listarMetas } from '../api/metasApi'
import {
  actualizarTransaccion,
  crearTransaccion,
  eliminarTransaccion,
  listarTransacciones,
  type TipoTransaccion,
  type TransaccionResponse,
} from '../api/transaccionesApi'

function formatearMonto(monto: number): string {
  return monto.toLocaleString('es-AR', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

function formatearFecha(fecha: string): string {
  const [anio, mes, dia] = fecha.split('-')
  return `${dia}/${mes}/${anio}`
}

const hoy = new Date().toISOString().slice(0, 10)

const ESTADO_INICIAL = {
  categoria: '',
  tipo: 'GASTO' as TipoTransaccion,
  monto: '',
  descripcion: '',
  fecha: hoy,
}

export function TransaccionesPage() {
  const { token } = useAuth()

  const [transacciones, setTransacciones] = useState<TransaccionResponse[]>([])
  const [cargandoLista, setCargandoLista] = useState(true)
  const [errorLista, setErrorLista] = useState<string | null>(null)

  const [mostrarFormulario, setMostrarFormulario] = useState(false)
  const [editandoId, setEditandoId] = useState<number | null>(null)
  const [form, setForm] = useState(ESTADO_INICIAL)
  const [errorFormulario, setErrorFormulario] = useState<string | null>(null)
  const [guardando, setGuardando] = useState(false)

  // Categorias disponibles para el combo: unicamente las que ya existen en Presupuestos
  // (dedupeadas), para que una transaccion siempre pueda calzar con su presupuesto.
  const [categorias, setCategorias] = useState<string[]>([])
  const [cargandoCategorias, setCargandoCategorias] = useState(true)

  // Nombres de metas de ahorro (solo para el chequeo de abajo, nunca se muestran en el
  // combo): un GASTO con esta categoria le baja el acumulado a una meta sin pasar por
  // la validacion de saldo de POST /api/metas/{id}/retiros, asi que esta pantalla lo
  // bloquea y manda al usuario a usar "Retirar" en Metas.
  const [nombresMetas, setNombresMetas] = useState<string[]>([])

  const cargarTransacciones = useCallback(async () => {
    if (!token) return

    setCargandoLista(true)
    setErrorLista(null)
    try {
      const datos = await listarTransacciones(token)
      datos.sort((a, b) => b.fecha.localeCompare(a.fecha))
      setTransacciones(datos)
    } catch (err) {
      setErrorLista(
        err instanceof Error ? err.message : 'Error inesperado al cargar las transacciones',
      )
    } finally {
      setCargandoLista(false)
    }
  }, [token])

  useEffect(() => {
    void cargarTransacciones()
  }, [cargarTransacciones])

  useEffect(() => {
    if (!token) return

    setCargandoCategorias(true)
    listarPresupuestos(token)
      .then((presupuestos) => {
        const nombres = Array.from(new Set(presupuestos.map((p) => p.nombreCategoria))).sort((a, b) =>
          a.localeCompare(b),
        )
        setCategorias(nombres)
      })
      .catch(() => setCategorias([]))
      .finally(() => setCargandoCategorias(false))
  }, [token])

  useEffect(() => {
    if (!token) return

    listarMetas(token)
      .then((metas) => setNombresMetas(metas.map((m) => m.nombre)))
      .catch(() => setNombresMetas([]))
  }, [token])

  function iniciarNueva() {
    setEditandoId(null)
    setForm(ESTADO_INICIAL)
    setErrorFormulario(null)
    setMostrarFormulario(true)
  }

  function iniciarEdicion(transaccion: TransaccionResponse) {
    setEditandoId(transaccion.id)
    setForm({
      categoria: transaccion.categoria,
      tipo: transaccion.tipo,
      monto: String(transaccion.monto),
      descripcion: transaccion.descripcion ?? '',
      fecha: transaccion.fecha,
    })
    setErrorFormulario(null)
    setMostrarFormulario(true)
  }

  function cancelarFormulario() {
    setMostrarFormulario(false)
    setEditandoId(null)
    setForm(ESTADO_INICIAL)
    setErrorFormulario(null)
  }

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    if (!token) return

    setErrorFormulario(null)

    // Un GASTO contra el nombre de una meta de ahorro baja su acumulado sin pasar por
    // la validacion de saldo (monto <= acumulado) que si corre en POST /api/metas/{id}/
    // retiros -- bloqueado tanto al crear como al editar (editar una transaccion vieja
    // que ya tenia esa categoria tiene el mismo efecto que crear una nueva).
    const esMeta = nombresMetas.some((nombre) => nombre.toLowerCase() === form.categoria.toLowerCase())
    if (form.tipo === 'GASTO' && esMeta) {
      setErrorFormulario(
        `"${form.categoria}" es una meta de ahorro. Para retirar de ella usa el boton ` +
          '"Retirar" en la pantalla de Metas: asi se valida que no quede saldo negativo.',
      )
      return
    }

    setGuardando(true)

    const data = {
      categoria: form.categoria,
      tipo: form.tipo,
      monto: Number(form.monto),
      descripcion: form.descripcion || undefined,
      fecha: form.fecha,
    }

    try {
      if (editandoId !== null) {
        await actualizarTransaccion(token, editandoId, data)
      } else {
        await crearTransaccion(token, data)
      }
      cancelarFormulario()
      await cargarTransacciones()
    } catch (err) {
      setErrorFormulario(
        err instanceof Error ? err.message : 'Error inesperado al guardar la transaccion',
      )
    } finally {
      setGuardando(false)
    }
  }

  async function handleEliminar(id: number) {
    if (!token) return
    if (!window.confirm('Eliminar esta transaccion?')) return

    try {
      await eliminarTransaccion(token, id)
      await cargarTransacciones()
    } catch (err) {
      setErrorLista(
        err instanceof Error ? err.message : 'Error inesperado al eliminar la transaccion',
      )
    }
  }

  // La categoria actual del formulario puede no estar en `categorias` (ej. se esta
  // editando una transaccion vieja cuyo presupuesto ya se elimino) - se agrega igual
  // para no perder el valor al abrir el formulario.
  const opcionesCategoria =
    form.categoria && !categorias.includes(form.categoria)
      ? [...categorias, form.categoria].sort((a, b) => a.localeCompare(b))
      : categorias

  return (
    <div className="mx-auto max-w-3xl">
      <header className="mb-6">
        <p className="text-xs font-bold uppercase tracking-wider text-accent">Presupuestos</p>
        <h1 className="mt-1 text-2xl font-bold text-ink">Transacciones</h1>
      </header>

      <div className="mb-6">
        <button
          type="button"
          onClick={() => (mostrarFormulario ? cancelarFormulario() : iniciarNueva())}
          disabled={!mostrarFormulario && !cargandoCategorias && categorias.length === 0}
          className="rounded-xl bg-accent px-4 py-2 text-sm font-bold text-accent-ink transition hover:opacity-90 disabled:cursor-not-allowed disabled:opacity-50"
        >
          {mostrarFormulario ? 'Cancelar' : '+ Nueva transaccion'}
        </button>
        {!cargandoCategorias && categorias.length === 0 && (
          <p className="mt-2 text-sm text-ink-muted">
            Todavia no tenes presupuestos creados. Crea uno primero en{' '}
            <Link to="/dashboard" className="text-accent hover:underline">
              Presupuestos
            </Link>{' '}
            para poder registrar transacciones.
          </p>
        )}
      </div>

      {mostrarFormulario && (
        <form
          onSubmit={handleSubmit}
          className="mb-6 space-y-4 rounded-[20px] border border-border bg-surface p-6 shadow-sm"
        >
          <h2 className="text-sm font-medium text-ink-muted">
            {editandoId !== null ? 'Editar transaccion' : 'Nueva transaccion'}
          </h2>

          {errorFormulario && (
            <p className="rounded-xl border border-danger/30 bg-danger-soft px-3 py-2 text-sm text-danger">
              {errorFormulario}
            </p>
          )}

          <div className="grid grid-cols-2 gap-4">
            <div>
              <label htmlFor="categoria" className="mb-1 block text-sm font-medium text-ink-muted">
                Categoria
              </label>
              <select
                id="categoria"
                required
                value={form.categoria}
                onChange={(event) => setForm({ ...form, categoria: event.target.value })}
                className="w-full rounded-xl border border-border bg-bg px-3 py-2 text-sm text-ink outline-none focus:ring-2 focus:ring-accent"
              >
                <option value="" disabled>
                  Selecciona una categoria
                </option>
                {opcionesCategoria.map((nombre) => (
                  <option key={nombre} value={nombre}>
                    {nombre}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label htmlFor="tipo" className="mb-1 block text-sm font-medium text-ink-muted">
                Tipo
              </label>
              <select
                id="tipo"
                required
                value={form.tipo}
                onChange={(event) =>
                  setForm({ ...form, tipo: event.target.value as TipoTransaccion })
                }
                className="w-full rounded-xl border border-border bg-bg px-3 py-2 text-sm text-ink outline-none focus:ring-2 focus:ring-accent"
              >
                <option value="GASTO">Gasto</option>
                <option value="INGRESO">Ingreso</option>
              </select>
            </div>
          </div>

          <div className="grid grid-cols-2 gap-4">
            <div>
              <label htmlFor="monto" className="mb-1 block text-sm font-medium text-ink-muted">
                Monto
              </label>
              <input
                id="monto"
                type="number"
                min="0.01"
                step="0.01"
                required
                value={form.monto}
                onChange={(event) => setForm({ ...form, monto: event.target.value })}
                className="w-full rounded-xl border border-border bg-bg px-3 py-2 text-sm text-ink outline-none focus:ring-2 focus:ring-accent"
              />
            </div>

            <div>
              <label htmlFor="fecha" className="mb-1 block text-sm font-medium text-ink-muted">
                Fecha
              </label>
              <input
                id="fecha"
                type="date"
                required
                value={form.fecha}
                onChange={(event) => setForm({ ...form, fecha: event.target.value })}
                className="w-full rounded-xl border border-border bg-bg px-3 py-2 text-sm text-ink outline-none focus:ring-2 focus:ring-accent"
              />
            </div>
          </div>

          <div>
            <label htmlFor="descripcion" className="mb-1 block text-sm font-medium text-ink-muted">
              Descripcion (opcional)
            </label>
            <input
              id="descripcion"
              type="text"
              value={form.descripcion}
              onChange={(event) => setForm({ ...form, descripcion: event.target.value })}
              className="w-full rounded-xl border border-border bg-bg px-3 py-2 text-sm text-ink outline-none focus:ring-2 focus:ring-accent"
            />
          </div>

          <button
            type="submit"
            disabled={guardando}
            className="w-full rounded-xl bg-accent py-2 text-sm font-bold text-accent-ink transition hover:opacity-90 disabled:opacity-50"
          >
            {guardando ? 'Guardando...' : 'Guardar'}
          </button>
        </form>
      )}

      {cargandoLista && <p className="text-sm text-ink-muted">Cargando transacciones...</p>}

      {errorLista && (
        <p className="rounded-xl border border-danger/30 bg-danger-soft px-3 py-2 text-sm text-danger">
          {errorLista}
        </p>
      )}

      {!cargandoLista && !errorLista && transacciones.length === 0 && (
        <p className="rounded-[20px] border border-border bg-surface px-4 py-6 text-center text-sm text-ink-muted">
          Todavia no registraste ninguna transaccion.
        </p>
      )}

      {!cargandoLista && !errorLista && transacciones.length > 0 && (
        <ul className="space-y-2">
          {transacciones.map((transaccion) => (
            <li
              key={transaccion.id}
              onClick={() => iniciarEdicion(transaccion)}
              onKeyDown={(event) => {
                if (event.key === 'Enter') iniciarEdicion(transaccion)
              }}
              role="button"
              tabIndex={0}
              className="flex cursor-pointer items-center justify-between rounded-[20px] border border-border bg-surface p-4 shadow-sm transition hover:border-accent/40 focus:outline-none focus:ring-2 focus:ring-accent"
            >
              <div>
                <p className="text-sm font-medium text-ink">
                  {transaccion.categoria}
                  {transaccion.descripcion && (
                    <span className="font-normal text-ink-muted"> — {transaccion.descripcion}</span>
                  )}
                </p>
                <p className="text-xs text-ink-muted">{formatearFecha(transaccion.fecha)}</p>
              </div>

              <div className="flex items-center gap-4">
                <span
                  className={`text-sm font-bold ${
                    transaccion.tipo === 'GASTO' ? 'text-danger' : 'text-accent'
                  }`}
                >
                  {transaccion.tipo === 'GASTO' ? '-' : '+'}${formatearMonto(transaccion.monto)}
                </span>
                <button
                  type="button"
                  onClick={(event) => {
                    event.stopPropagation()
                    handleEliminar(transaccion.id)
                  }}
                  className="text-sm text-danger hover:underline"
                >
                  Eliminar
                </button>
              </div>
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}
