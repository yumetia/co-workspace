import { useQuery, useQueryClient } from '@tanstack/react-query'
import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react'
import { getMe, login as loginRequest, type Credentials } from '../../api/auth'
import { setUnauthorizedHandler } from '../../api/client'
import { tokenStorage } from '../../lib/tokenStorage'
import { AuthContext, ME_QUERY_KEY, type AuthContextValue } from './authContext'

/**
 * Session de l'utilisateur. Une seule source de vérité : la requête `GET /api/auth/me`.
 * À la déconnexion, le jeton ET tout le cache de données sont effacés,
 * pour qu'un autre utilisateur du même navigateur ne voie jamais les données du précédent.
 */
export function AuthProvider({ children }: { children: ReactNode }) {
  const queryClient = useQueryClient()
  const [token, setToken] = useState<string | null>(() => tokenStorage.get())

  const me = useQuery({
    queryKey: ME_QUERY_KEY,
    queryFn: getMe,
    enabled: token !== null,
    staleTime: 5 * 60_000,
  })

  const logout = useCallback(() => {
    tokenStorage.clear()
    setToken(null)
    queryClient.clear()
  }, [queryClient])

  // Jeton expiré ou compte désactivé : l'API répond 401, on déconnecte.
  useEffect(() => {
    setUnauthorizedHandler(logout)
    return () => setUnauthorizedHandler(null)
  }, [logout])

  const login = useCallback(
    async (credentials: Credentials) => {
      const response = await loginRequest(credentials)
      tokenStorage.set(response.token)
      queryClient.setQueryData(ME_QUERY_KEY, response.user)
      setToken(response.token)
      return response.user
    },
    [queryClient],
  )

  const value = useMemo<AuthContextValue>(
    () => ({
      user: token ? (me.data ?? null) : null,
      isLoading: token !== null && me.isPending,
      login,
      logout,
    }),
    [token, me.data, me.isPending, login, logout],
  )

  return <AuthContext value={value}>{children}</AuthContext>
}
