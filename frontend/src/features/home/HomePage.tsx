import { Link } from 'react-router'
import { useAuth } from '../auth/authContext'

/**
 * Page d'accueil provisoire des membres connectés.
 * Elle sera remplacée par le plan des espaces (module Visualisation).
 */
export function HomePage() {
  const { user } = useAuth()

  return (
    <section className="space-y-4">
      <h1 className="text-2xl font-bold">Bonjour {user?.firstName} 👋</h1>
      <p className="text-slate-600">
        Réservez votre poste en open space ou une salle de réunion en quelques clics.
      </p>
      {user?.role === 'ADMIN' && (
        <Link
          to="/admin/pending"
          className="text-brand-600 inline-block font-medium hover:underline"
        >
          Voir les inscriptions en attente
        </Link>
      )}
    </section>
  )
}
