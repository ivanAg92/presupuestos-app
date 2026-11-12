import { Outlet } from 'react-router-dom'
import { Sidebar } from './Sidebar'
import { UserMenu } from './UserMenu'

/**
 * Layout compartido por las pantallas autenticadas: sidebar de navegacion a la
 * izquierda + barra superior con el menu de usuario. El contenido de cada pantalla
 * (DashboardPage, TransaccionesPage, ...) se renderiza en el <Outlet/>.
 */
export function AppLayout() {
  return (
    <div className="flex min-h-screen bg-bg">
      <Sidebar />
      <div className="flex-1">
        <div className="flex justify-end px-4 py-4 sm:px-8">
          <UserMenu />
        </div>
        <main className="px-4 pb-10 sm:px-8">
          <Outlet />
        </main>
      </div>
    </div>
  )
}
