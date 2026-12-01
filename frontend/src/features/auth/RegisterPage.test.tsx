import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { mockApi, problem } from '../../test/mockApi'
import { renderApp } from '../../test/renderApp'

async function fillForm(password: string) {
  await userEvent.type(screen.getByLabelText('Prénom'), 'Nina')
  await userEvent.type(screen.getByLabelText('Nom'), 'Roux')
  await userEvent.type(screen.getByLabelText('Email'), 'nina@example.com')
  await userEvent.type(screen.getByLabelText('Mot de passe'), password)
  await userEvent.type(screen.getByLabelText('Confirmer le mot de passe'), password)
  await userEvent.click(screen.getByRole('button', { name: 'Créer mon compte' }))
}

describe("page d'inscription", () => {
  it("bloque un mot de passe trop faible sans appeler l'API (mêmes règles que le serveur)", async () => {
    const fetchMock = mockApi({})
    renderApp('/register')

    await fillForm('onlyletters')

    expect(
      await screen.findByText('Le mot de passe doit contenir au moins une lettre et un chiffre.'),
    ).toBeInTheDocument()
    expect(fetchMock).not.toHaveBeenCalled()
  })

  it("affiche l'erreur renvoyée par le serveur sous le champ concerné", async () => {
    mockApi({
      'POST /api/auth/register': () =>
        problem(400, 'Certains champs sont invalides.', {
          email: 'Cette adresse ne peut pas être utilisée.',
        }),
    })
    renderApp('/register')

    await fillForm('Secret123')

    const message = await screen.findByText('Cette adresse ne peut pas être utilisée.')
    const emailInput = screen.getByLabelText('Email')
    expect(emailInput).toHaveAttribute('aria-invalid', 'true')
    expect(emailInput.getAttribute('aria-describedby')).toContain(message.id)
  })
})
