import { createContext, useCallback, useContext, useState, type ReactNode } from 'react'
import { login as loginRequest } from '../api/usuariosApi'

const TOKEN_STORAGE_KEY = 'authToken'

interface AuthContextValue {
  token: string | null
  isAuthenticated: boolean
  login: (email: string, password: string) => Promise<void>
  logout: () => void
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [token, setToken] = useState<string | null>(() =>
    localStorage.getItem(TOKEN_STORAGE_KEY),
  )

  const login = useCallback(async (email: string, password: string) => {
    const { token: nuevoToken } = await loginRequest(email, password)
    localStorage.setItem(TOKEN_STORAGE_KEY, nuevoToken)
    setToken(nuevoToken)
  }, [])

  const logout = useCallback(() => {
    localStorage.removeItem(TOKEN_STORAGE_KEY)
    setToken(null)
  }, [])

  const value: AuthContextValue = {
    token,
    isAuthenticated: token !== null,
    login,
    logout,
  }

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth(): AuthContextValue {
  const context = useContext(AuthContext)
  if (!context) {
    throw new Error('useAuth debe usarse dentro de un <AuthProvider>')
  }
  return context
}
