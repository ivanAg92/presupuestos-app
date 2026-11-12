/**
 * Error HTTP con el mensaje real devuelto por el backend. Los tres servicios usan el
 * mismo formato: {timestamp, status, error} para errores simples, y agregan "detalles"
 * por campo cuando falla la validacion de @Valid.
 */
export class ApiError extends Error {
  status: number

  constructor(message: string, status: number) {
    super(message)
    this.name = 'ApiError'
    this.status = status
  }
}

/**
 * Extrae el mensaje real de una respuesta de error: prioriza "detalles" (validacion
 * por campo) y cae a "error" (el resto de los casos, incluido 401/403/404/409). Si el
 * body no es JSON valido, devuelve un mensaje generico con el status HTTP.
 */
export async function leerMensajeError(response: Response): Promise<string> {
  try {
    const data: unknown = await response.json()
    if (data && typeof data === 'object') {
      const { detalles, error } = data as { detalles?: unknown; error?: unknown }

      if (detalles && typeof detalles === 'object') {
        const mensajes = Object.values(detalles).filter(
          (valor): valor is string => typeof valor === 'string',
        )
        if (mensajes.length > 0) return mensajes.join(' ')
      }

      if (typeof error === 'string') return error
    }
  } catch {
    // el body no era JSON valido: se usa el fallback de abajo
  }

  return `Error inesperado (HTTP ${response.status})`
}

interface PeticionAutenticadaOptions {
  method?: 'GET' | 'POST' | 'PUT' | 'DELETE'
  body?: unknown
}

/**
 * Arma una peticion fetch con el header "Authorization: Bearer <token>" ya puesto,
 * parsea el JSON de la respuesta, y lanza ApiError con el mensaje real del backend
 * si la respuesta no es 2xx. Usado por presupuestosApi.ts y, mas adelante,
 * transaccionesApi.ts — no duplicar esta logica ahi.
 */
export async function peticionAutenticada<T>(
  baseUrl: string,
  path: string,
  token: string,
  options: PeticionAutenticadaOptions = {},
): Promise<T> {
  const { method = 'GET', body } = options

  const headers: Record<string, string> = {
    Authorization: `Bearer ${token}`,
  }
  if (body !== undefined) {
    headers['Content-Type'] = 'application/json'
  }

  const response = await fetch(`${baseUrl}${path}`, {
    method,
    headers,
    body: body !== undefined ? JSON.stringify(body) : undefined,
  })

  if (!response.ok) {
    throw new ApiError(await leerMensajeError(response), response.status)
  }

  // 204 No Content (por ejemplo, un futuro DELETE) no tiene body para parsear.
  if (response.status === 204) {
    return undefined as T
  }

  return response.json() as Promise<T>
}
