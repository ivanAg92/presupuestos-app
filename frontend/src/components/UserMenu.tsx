import { useEffect, useRef, useState } from 'react'
import { useAuth } from '../context/AuthContext'
import { useTheme } from '../context/ThemeContext'

/**
 * Menu desplegable del usuario (avatar "IA" en el header). Pensado para crecer:
 * agregar una nueva opcion es agregar un <button role="menuitem"> mas adentro del
 * panel, no tocar la logica de apertura/cierre.
 */
export function UserMenu() {
  const { logout } = useAuth()
  const { theme, toggleTheme } = useTheme()
  const [abierto, setAbierto] = useState(false)
  const contenedorRef = useRef<HTMLDivElement>(null)

  useEffect(() => {
    if (!abierto) return

    function alHacerClickFuera(event: MouseEvent) {
      if (contenedorRef.current && !contenedorRef.current.contains(event.target as Node)) {
        setAbierto(false)
      }
    }

    function alPresionarTecla(event: KeyboardEvent) {
      if (event.key === 'Escape') setAbierto(false)
    }

    document.addEventListener('mousedown', alHacerClickFuera)
    document.addEventListener('keydown', alPresionarTecla)
    return () => {
      document.removeEventListener('mousedown', alHacerClickFuera)
      document.removeEventListener('keydown', alPresionarTecla)
    }
  }, [abierto])

  return (
    <div ref={contenedorRef} className="relative">
      <button
        type="button"
        onClick={() => setAbierto((valor) => !valor)}
        aria-haspopup="menu"
        aria-expanded={abierto}
        className="flex h-9 w-9 items-center justify-center rounded-full bg-accent-soft text-xs font-bold text-accent transition hover:opacity-80"
      >
        IA
      </button>

      {abierto && (
        <div
          role="menu"
          className="absolute right-0 z-10 mt-2 w-56 overflow-hidden rounded-xl border border-border bg-surface py-1 shadow-lg"
        >
          <button
            type="button"
            role="menuitem"
            onClick={toggleTheme}
            className="flex w-full items-center justify-between px-3 py-2 text-sm text-ink hover:bg-bg"
          >
            <span>Modo oscuro</span>
            <span
              className={`relative inline-flex h-5 w-9 shrink-0 items-center rounded-full transition ${
                theme === 'dark' ? 'bg-accent' : 'bg-track'
              }`}
            >
              <span
                className={`inline-block h-4 w-4 transform rounded-full bg-white shadow transition ${
                  theme === 'dark' ? 'translate-x-4' : 'translate-x-0.5'
                }`}
              />
            </span>
          </button>

          <div className="my-1 border-t border-border" />

          <button
            type="button"
            role="menuitem"
            onClick={logout}
            className="w-full px-3 py-2 text-left text-sm text-danger hover:bg-bg"
          >
            Cerrar sesion
          </button>
        </div>
      )}
    </div>
  )
}
