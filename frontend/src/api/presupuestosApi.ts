import { peticionAutenticada } from './httpClient'

const BASE_URL = import.meta.env.VITE_PRESUPUESTOS_URL

export type Periodicidad = 'MENSUAL' | 'QUINCENAL' | 'PERSONALIZADO'

export interface PresupuestoResponse {
  id: number
  usuarioId: number
  nombreCategoria: string
  montoLimiteMensual: number
  periodicidad: Periodicidad
  fechaInicio: string
  fechaFin: string
  // null cuando periodicidad no es MENSUAL (ver V2__periodo_flexible.sql).
  mes: number | null
  anio: number | null
  fechaCreacion: string
}

export interface PresupuestoRequest {
  nombreCategoria: string
  montoLimiteMensual: number
  periodicidad: Periodicidad
  // Cada uno solo se manda cuando aplica a la periodicidad elegida (ver DashboardPage):
  // si se omite, Jackson lo deserializa como null y las validaciones @Min/@Max del
  // backend no se disparan sobre un campo que no corresponde.
  mes?: number
  anio?: number
  quincena?: number
  fechaInicio?: string
  fechaFin?: string
}

export function listarPresupuestos(token: string): Promise<PresupuestoResponse[]> {
  return peticionAutenticada<PresupuestoResponse[]>(BASE_URL, '/api/presupuestos', token)
}

export function crearPresupuesto(
  token: string,
  data: PresupuestoRequest,
): Promise<PresupuestoResponse> {
  return peticionAutenticada<PresupuestoResponse>(BASE_URL, '/api/presupuestos', token, {
    method: 'POST',
    body: data,
  })
}

export interface ResumenPresupuestoResponse {
  presupuestoId: number
  nombreCategoria: string
  periodicidad: Periodicidad
  fechaInicio: string
  fechaFin: string
  mes: number | null
  anio: number | null
  montoLimiteMensual: number
  // Nullable: vienen en null cuando calculoDisponible es false (el backend no pudo
  // calcularlos, ej. transacciones-service caido).
  totalGastado: number | null
  disponible: number | null
  excedido: boolean | null
  calculoDisponible: boolean
}

export function obtenerResumen(token: string, id: number): Promise<ResumenPresupuestoResponse> {
  return peticionAutenticada<ResumenPresupuestoResponse>(
    BASE_URL,
    `/api/presupuestos/${id}/resumen`,
    token,
  )
}

export function actualizarMontoPresupuesto(
  token: string,
  id: number,
  montoLimiteMensual: number,
): Promise<PresupuestoResponse> {
  return peticionAutenticada<PresupuestoResponse>(BASE_URL, `/api/presupuestos/${id}`, token, {
    method: 'PUT',
    body: { montoLimiteMensual },
  })
}

export function eliminarPresupuesto(token: string, id: number): Promise<void> {
  return peticionAutenticada<void>(BASE_URL, `/api/presupuestos/${id}`, token, {
    method: 'DELETE',
  })
}
