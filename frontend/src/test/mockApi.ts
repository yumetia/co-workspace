import { vi } from 'vitest'
import type { User } from '../api/auth'

type Handler = (request: { body: unknown; headers: Headers }) => Response

/**
 * Remplace `fetch` par un faux serveur : chaque clé « MÉTHODE /chemin » renvoie une réponse.
 * Une requête non prévue fait échouer le test, pour ne jamais passer à côté d'un appel inattendu.
 */
export function mockApi(routes: Record<string, Handler>) {
  const fetchMock = vi.fn(async (input: RequestInfo | URL, init: RequestInit = {}) => {
    const key = `${(init.method ?? 'GET').toUpperCase()} ${String(input)}`
    const handler = routes[key]
    if (!handler) {
      throw new Error(`Requête non prévue dans le test : ${key}`)
    }
    const body = typeof init.body === 'string' ? JSON.parse(init.body) : init.body
    return handler({ body, headers: new Headers(init.headers) })
  })
  vi.stubGlobal('fetch', fetchMock)
  return fetchMock
}

export const json = (body: unknown, status = 200) =>
  new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } })

export const problem = (status: number, detail: string, errors?: Record<string, string>) =>
  json({ status, detail, ...(errors && { errors }) }, status)

export const member: User = {
  id: 2,
  email: 'alice@example.com',
  firstName: 'Alice',
  lastName: 'Martin',
  phone: null,
  photoUrl: null,
  role: 'MEMBER',
  status: 'ACTIVE',
  emailVerified: true,
  createdAt: '2026-12-01T09:00:00Z',
}
