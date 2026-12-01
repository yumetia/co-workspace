import { createContext, useContext } from 'react'
import type { Credentials, User } from '../../api/auth'

export type AuthContextValue = {
  /** Utilisateur connecté, ou null s'il n'y en a pas. */
  user: User | null
  /** Vrai tant que l'on vérifie un jeton déjà présent au chargement de la page. */
  isLoading: boolean
  login: (credentials: Credentials) => Promise<User>
  logout: () => void
}

export const AuthContext = createContext<AuthContextValue | null>(null)

export const ME_QUERY_KEY = ['auth', 'me'] as const

export function useAuth(): AuthContextValue {
  const context = useContext(AuthContext)
  if (!context) {
    throw new Error('useAuth doit être utilisé dans un AuthProvider')
  }
  return context
}
