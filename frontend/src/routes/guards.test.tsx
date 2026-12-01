import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { tokenStorage } from '../lib/tokenStorage'
import { json, member, mockApi, problem } from '../test/mockApi'
import { renderApp } from '../test/renderApp'

describe('accès aux pages et session', () => {
  it("renvoie un visiteur vers la connexion, puis vers la page qu'il demandait", async () => {
    mockApi({
      'POST /api/auth/login': () =>
        json({ token: 'jwt', expiresAt: '2030-01-01T00:00:00Z', user: member }),
    })
    const { router } = renderApp('/profile')

    expect(await screen.findByRole('heading', { name: 'Connexion' })).toBeInTheDocument()

    await userEvent.type(screen.getByLabelText('Email'), member.email)
    await userEvent.type(screen.getByLabelText('Mot de passe'), 'Secret123')
    await userEvent.click(screen.getByRole('button', { name: 'Se connecter' }))

    expect(await screen.findByRole('heading', { name: 'Mon profil' })).toBeInTheDocument()
    expect(router.state.location.pathname).toBe('/profile')
    expect(tokenStorage.get()).toBe('jwt')
  })

  it('réserve le plan 3D aux membres connectés', async () => {
    mockApi({})

    renderApp('/plan')

    expect(await screen.findByRole('heading', { name: 'Connexion' })).toBeInTheDocument()
  })

  it("refuse la page d'administration à un membre", async () => {
    tokenStorage.set('jwt')
    mockApi({ 'GET /api/auth/me': () => json(member) })

    renderApp('/admin/pending')

    expect(await screen.findByRole('heading', { name: 'Accès refusé' })).toBeInTheDocument()
  })

  it('session expirée : jeton effacé et retour à la connexion', async () => {
    tokenStorage.set('expired')
    mockApi({ 'GET /api/auth/me': () => problem(401, 'Authentification requise.') })

    renderApp('/profile')

    expect(await screen.findByRole('heading', { name: 'Connexion' })).toBeInTheDocument()
    expect(tokenStorage.get()).toBeNull()
  })

  it('la déconnexion efface le jeton et les données du membre', async () => {
    tokenStorage.set('jwt')
    mockApi({ 'GET /api/auth/me': () => json(member) })
    const { queryClient } = renderApp('/profile')
    await screen.findByRole('heading', { name: 'Mon profil' })

    await userEvent.click(screen.getByRole('button', { name: 'Se déconnecter' }))

    expect(await screen.findByRole('heading', { name: 'Connexion' })).toBeInTheDocument()
    expect(tokenStorage.get()).toBeNull()
    const cachedData = queryClient
      .getQueryCache()
      .getAll()
      .map((query) => query.state.data)
    expect(cachedData.filter((data) => data !== undefined)).toHaveLength(0)
  })
})
