import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render } from '@testing-library/react'
import { StrictMode } from 'react'
import { createMemoryRouter, RouterProvider } from 'react-router'
import { AuthProvider } from '../features/auth/AuthProvider'
import { routes } from '../routes/router'

/**
 * Rend l'application complète (vraies routes, vraie gestion de session) à l'adresse donnée,
 * avec un cache de données neuf. `strict` reproduit le mode strict de React utilisé en développement.
 */
export function renderApp(path = '/', { strict = false } = {}) {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false }, mutations: { retry: false } },
  })
  const router = createMemoryRouter(routes, { initialEntries: [path] })
  const app = (
    <QueryClientProvider client={queryClient}>
      <AuthProvider>
        <RouterProvider router={router} />
      </AuthProvider>
    </QueryClientProvider>
  )
  return { ...render(strict ? <StrictMode>{app}</StrictMode> : app), router, queryClient }
}
