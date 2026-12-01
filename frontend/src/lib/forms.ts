import type { FieldValues, Path, UseFormSetError } from 'react-hook-form'
import { ApiError } from '../api/client'

const GENERIC_ERROR = 'Une erreur est survenue. Vérifiez votre connexion puis réessayez.'

/**
 * Affiche une erreur de l'API dans un formulaire React Hook Form :
 * les erreurs de champ renvoyées par le serveur s'affichent sous le champ concerné,
 * le reste dans le message global (`errors.root.server`).
 */
export function applyApiErrors<T extends FieldValues>(
  error: unknown,
  setError: UseFormSetError<T>,
  fields: readonly Path<T>[],
): void {
  if (!(error instanceof ApiError)) {
    setError('root.server', { message: GENERIC_ERROR })
    return
  }
  let fieldErrorShown = false
  for (const [field, message] of Object.entries(error.fieldErrors)) {
    if ((fields as readonly string[]).includes(field)) {
      setError(field as Path<T>, { type: 'server', message })
      fieldErrorShown = true
    }
  }
  if (!fieldErrorShown) {
    setError('root.server', { message: error.message })
  }
}
