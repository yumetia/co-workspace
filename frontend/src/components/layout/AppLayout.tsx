import { useState } from 'react'
import { Link, NavLink, Outlet } from 'react-router'
import { useAuth } from '../../features/auth/authContext'

type NavItem = { to: string; label: string; end?: boolean }

/** Liens selon l'état de connexion et le rôle : chaque module ajoutera son entrée ici. */
const MEMBER_LINKS: NavItem[] = [
  { to: '/', label: 'Accueil', end: true },
  { to: '/plan', label: 'Plan 3D' },
  { to: '/profile', label: 'Mon profil' },
]
const ADMIN_LINKS: NavItem[] = [{ to: '/admin/pending', label: 'Inscriptions' }]
const GUEST_LINKS: NavItem[] = [
  { to: '/login', label: 'Connexion' },
  { to: '/register', label: 'Inscription' },
]

export function AppLayout() {
  const { user, logout } = useAuth()
  const [menuOpen, setMenuOpen] = useState(false)

  const links = !user
    ? GUEST_LINKS
    : user.role === 'ADMIN'
      ? [...MEMBER_LINKS, ...ADMIN_LINKS]
      : MEMBER_LINKS
  const closeMenu = () => setMenuOpen(false)

  return (
    <div className="flex min-h-screen flex-col">
      <header className="sticky top-0 z-20 border-b border-slate-200/70 bg-white/85 backdrop-blur-xl">
        <div className="mx-auto flex h-16 max-w-7xl items-center justify-between px-6">
          <Link to="/" className="text-lg font-semibold tracking-tight text-slate-950">
            CoWork'Space
          </Link>

          <button
            type="button"
            className="rounded-full p-2 text-slate-600 transition hover:bg-slate-100 md:hidden"
            aria-label="Ouvrir le menu"
            aria-expanded={menuOpen}
            aria-controls="main-nav"
            onClick={() => setMenuOpen((open) => !open)}
          >
            <span aria-hidden="true">☰</span>
          </button>

          <nav
            id="main-nav"
            aria-label="Navigation principale"
            className={`${menuOpen ? 'flex' : 'hidden'} absolute top-16 right-0 left-0 z-10 flex-col gap-1 border-b border-slate-200 bg-white/95 p-4 shadow-lg backdrop-blur-xl md:static md:flex md:flex-row md:items-center md:border-0 md:bg-transparent md:p-0 md:shadow-none md:backdrop-blur-none`}
          >
            {links.map((link) => (
              <NavLink
                key={link.to}
                to={link.to}
                end={link.end}
                onClick={closeMenu}
                className={({ isActive }) =>
                  `rounded-full px-4 py-2 text-sm font-medium transition-colors ${
                    isActive
                      ? 'bg-slate-100 text-slate-950'
                      : 'text-slate-500 hover:bg-slate-50 hover:text-slate-900'
                  }`
                }
              >
                {link.label}
              </NavLink>
            ))}
            {user && (
              <div className="mt-2 flex items-center gap-3 border-t border-slate-200 pt-3 md:mt-0 md:ml-3 md:border-t-0 md:border-l md:pt-0 md:pl-3">
                <span className="text-sm text-slate-600">{user.firstName}</span>
                <button
                  type="button"
                  onClick={() => {
                    closeMenu()
                    logout()
                  }}
                  className="rounded-md px-3 py-2 text-sm font-medium text-slate-600 hover:bg-slate-100"
                >
                  Se déconnecter
                </button>
              </div>
            )}
          </nav>
        </div>
      </header>

      <main className="mx-auto w-full max-w-7xl flex-1 px-6 py-10 md:py-14">
        <Outlet />
      </main>

      <footer className="border-t border-slate-100 py-5 text-center text-xs text-slate-400">
        CoWork'Space · Réservation d'espaces de travail
      </footer>
    </div>
  )
}
