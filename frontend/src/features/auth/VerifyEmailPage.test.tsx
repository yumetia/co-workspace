import { screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import { json, mockApi } from '../../test/mockApi'
import { renderApp } from '../../test/renderApp'

describe('confirmation de l’email', () => {
  it('utilise le lien une seule fois, même en mode strict de React (double exécution des effets)', async () => {
    const fetchMock = mockApi({
      'POST /api/auth/verify-email': () => json({ message: 'Votre adresse email est confirmée.' }),
    })

    renderApp('/verify-email?token=abc', { strict: true })

    expect(await screen.findByText('Votre adresse email est confirmée.')).toBeInTheDocument()
    expect(fetchMock).toHaveBeenCalledOnce()
  })
})
