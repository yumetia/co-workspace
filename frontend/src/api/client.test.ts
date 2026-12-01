import { afterEach, describe, expect, it, vi } from 'vitest'
import { tokenStorage } from '../lib/tokenStorage'
import { json, mockApi, problem } from '../test/mockApi'
import { ApiError, apiFetch, setUnauthorizedHandler } from './client'

describe('apiFetch', () => {
  afterEach(() => setUnauthorizedHandler(null))

  it("ajoute le jeton JWT quand l'utilisateur est connecté", async () => {
    tokenStorage.set('abc')
    const fetchMock = mockApi({ 'GET /api/test': () => json({}) })

    await apiFetch('/api/test')

    const [, init] = fetchMock.mock.calls[0] as [string, RequestInit]
    expect(new Headers(init.headers).get('Authorization')).toBe('Bearer abc')
  })

  it('envoie un FormData tel quel (upload de photo), sans le convertir en JSON', async () => {
    const fetchMock = mockApi({ 'POST /api/upload': () => json({}) })
    const form = new FormData()
    form.append('file', new Blob(['x']), 'photo.png')

    await apiFetch('/api/upload', { method: 'POST', body: form })

    const [, init] = fetchMock.mock.calls[0] as [string, RequestInit]
    expect(init.body).toBe(form)
    expect(new Headers(init.headers).has('Content-Type')).toBe(false)
  })

  it('transforme une réponse ProblemDetail en ApiError avec les erreurs par champ', async () => {
    mockApi({
      'GET /api/test': () =>
        problem(400, 'Certains champs sont invalides.', { email: 'Email invalide' }),
    })

    const error = await apiFetch('/api/test').catch((e: unknown) => e)

    expect(error).toBeInstanceOf(ApiError)
    expect(error).toMatchObject({ status: 400, fieldErrors: { email: 'Email invalide' } })
  })

  it('déconnecte sur un 401 avec jeton (session expirée), mais pas sur un échec de connexion', async () => {
    const onUnauthorized = vi.fn()
    setUnauthorizedHandler(onUnauthorized)
    mockApi({
      'POST /api/auth/login': () => problem(401, 'Email ou mot de passe incorrect.'),
      'GET /api/auth/me': () => problem(401, 'Authentification requise.'),
    })

    await apiFetch('/api/auth/login', { method: 'POST', body: {} }).catch(() => undefined)
    expect(onUnauthorized).not.toHaveBeenCalled()

    tokenStorage.set('expired')
    await apiFetch('/api/auth/me').catch(() => undefined)
    expect(onUnauthorized).toHaveBeenCalledOnce()
  })
})
