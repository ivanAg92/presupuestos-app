import { peticionAutenticada } from './httpClient'

const BASE_URL = import.meta.env.VITE_PRESUPUESTOS_URL

export interface MetaAhorroResponse {
  id: number
  usuarioId: number
  nombre: string
  montoObjetivo: number
  fechaObjetivo: string | null
  fechaCreacion: string
}

export interface MetaAhorroRequest {
  nombre: string
  montoObjetivo: number
  fechaObjetivo?: string
}

export function listarMetas(token: string): Promise<MetaAhorroResponse[]> {
  return peticionAutenticada<MetaAhorroResponse[]>(BASE_URL, '/api/metas', token)
}

export function crearMeta(token: string, data: MetaAhorroRequest): Promise<MetaAhorroResponse> {
  return peticionAutenticada<MetaAhorroResponse>(BASE_URL, '/api/metas', token, {
    method: 'POST',
    body: data,
  })
}

// El nombre es inmutable despues de creada: el backend rechaza (400) si request.nombre
// no coincide exacto con el guardado. Igual hay que mandarlo (el body lo exige), por eso
// MetaAhorroRequest no tiene una variante separada para actualizar.
export function actualizarMeta(
  token: string,
  id: number,
  data: MetaAhorroRequest,
): Promise<MetaAhorroResponse> {
  return peticionAutenticada<MetaAhorroResponse>(BASE_URL, `/api/metas/${id}`, token, {
    method: 'PUT',
    body: data,
  })
}

export function eliminarMeta(token: string, id: number): Promise<void> {
  return peticionAutenticada<void>(BASE_URL, `/api/metas/${id}`, token, {
    method: 'DELETE',
  })
}

export interface ResumenMetaAhorroResponse {
  metaId: number
  nombre: string
  montoObjetivo: number
  fechaObjetivo: string | null
  // Nullable: vienen en null cuando calculoDisponible es false (transacciones-service
  // no respondio). porcentaje puede superar 100 (meta sobrecumplida).
  acumulado: number | null
  faltante: number | null
  porcentaje: number | null
  completada: boolean | null
  calculoDisponible: boolean
}

export function obtenerResumenMeta(token: string, id: number): Promise<ResumenMetaAhorroResponse> {
  return peticionAutenticada<ResumenMetaAhorroResponse>(BASE_URL, `/api/metas/${id}/resumen`, token)
}

export interface RetiroRequest {
  monto: number
  descripcion?: string
}

// Devuelve el resumen YA actualizado (acumuladoNuevo = acumuladoActual - monto,
// calculado por el backend sin una tercera llamada) -- no hace falta volver a pedir el
// resumen aparte en el camino exitoso.
export function retirarDeMeta(
  token: string,
  id: number,
  data: RetiroRequest,
): Promise<ResumenMetaAhorroResponse> {
  return peticionAutenticada<ResumenMetaAhorroResponse>(BASE_URL, `/api/metas/${id}/retiros`, token, {
    method: 'POST',
    body: data,
  })
}
