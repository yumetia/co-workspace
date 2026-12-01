import { Navigate, Outlet, useLocation } from 'react-router'
import { PageLoader } from '../components/ui/PageLoader'
import { useAuth } from '../features/auth/authContext'

/** Pages réservées aux membres connectés : sinon, connexion puis retour à la page demandée. */
export function RequireAuth() {
  const { user, isLoading } = useAuth()
  const location = useLocation()

  if (isLoading) return <PageLoader />
  if (!user) return <Navigate to="/login" replace state={{ from: location.pathname }} />
  return <Outlet />
}

/** Pages réservées aux administrateurs (l'API refuse de toute façon les autres). */
export function RequireAdmin() {
  const { user } = useAuth()

  if (user?.role !== 'ADMIN') {
    return (
      <section className="mx-auto max-w-md py-16 text-center">
        <h1 className="text-xl font-semibold">Accès refusé</h1>
        <p className="mt-2 text-slate-600">Cette page est réservée aux administrateurs.</p>
      </section>
    )
  }
  return <Outlet />
}

/**
 * Pages de connexion et d'inscription : inutiles pour un utilisateur déjà connecté.
 * Dès la connexion réussie, renvoie vers la page demandée avant la connexion (chemin interne
 * transmis par {@link RequireAuth} dans l'état de navigation, jamais par l'URL : pas de redirection ouverte).
 */
export function GuestOnly() {
  const { user, isLoading } = useAuth()
  const location = useLocation()

  if (isLoading) return <PageLoader />
  if (user) {
    const from = (location.state as { from?: string } | null)?.from
    return <Navigate to={from?.startsWith('/') ? from : '/'} replace />
  }
  return <Outlet />
}
