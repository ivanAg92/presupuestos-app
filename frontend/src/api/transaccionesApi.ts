import { peticionAutenticada } from './httpClient'

const BASE_URL = import.meta.env.VITE_TRANSACCIONES_URL

export type TipoTransaccion = 'INGRESO' | 'GASTO'

export interface TransaccionResponse {
  id: number
  usuarioId: number
  categoria: string
  tipo: TipoTransaccion
  monto: number
  descripcion: string | null
  fecha: string
  mes: number
  anio: number
  fechaCreacion: string
}

export interface TransaccionRequest {
  categoria: string
  tipo: TipoTransaccion
  monto: number
  descripcion?: string
  fecha: string
}

export function listarTransacciones(token: string): Promise<TransaccionResponse[]> {
  return peticionAutenticada<TransaccionResponse[]>(BASE_URL, '/api/transacciones', token)
}

export function crearTransaccion(
  token: string,
  data: TransaccionRequest,
): Promise<TransaccionResponse> {
  return peticionAutenticada<TransaccionResponse>(BASE_URL, '/api/transacciones', token, {
    method: 'POST',
    body: data,
  })
}

export function actualizarTransaccion(
  token: string,
  id: number,
  data: TransaccionRequest,
): Promise<TransaccionResponse> {
  return peticionAutenticada<TransaccionResponse>(BASE_URL, `/api/transacciones/${id}`, token, {
    method: 'PUT',
    body: data,
  })
}

export function eliminarTransaccion(token: string, id: number): Promise<void> {
  return peticionAutenticada<void>(BASE_URL, `/api/transacciones/${id}`, token, {
    method: 'DELETE',
  })
}
