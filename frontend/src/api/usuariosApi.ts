import { ApiError, leerMensajeError } from './httpClient'

const BASE_URL = import.meta.env.VITE_USUARIOS_URL

export interface LoginResponse {
  token: string
}

export interface UsuarioResponse {
  id: number
  nombre: string
  email: string
  fechaCreacion: string
}

// Re-exportado por compatibilidad: quien ya importaba ApiError desde aca sigue funcionando.
export { ApiError }

export async function login(email: string, password: string): Promise<LoginResponse> {
  const response = await fetch(`${BASE_URL}/api/auth/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email, password }),
  })

  if (!response.ok) {
    throw new ApiError(await leerMensajeError(response), response.status)
  }

  return response.json() as Promise<LoginResponse>
}

export async function register(
  nombre: string,
  email: string,
  password: string,
): Promise<UsuarioResponse> {
  const response = await fetch(`${BASE_URL}/api/auth/register`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ nombre, email, password }),
  })

  if (!response.ok) {
    throw new ApiError(await leerMensajeError(response), response.status)
  }

  return response.json() as Promise<UsuarioResponse>
}
