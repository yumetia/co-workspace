import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useEffect, useId, useState, type ChangeEvent } from 'react'
import type { User } from '../../api/auth'
import { deletePhoto, uploadPhoto } from '../../api/users'
import { Alert } from '../../components/ui/Alert'
import { Button } from '../../components/ui/Button'
import { ME_QUERY_KEY } from '../auth/authContext'
import { ProfileCard } from './ProfileCard'

const MAX_SIZE_BYTES = 2 * 1024 * 1024
const ACCEPTED_TYPES = ['image/jpeg', 'image/png', 'image/webp']

export function PhotoSection({ user }: { user: User }) {
  const queryClient = useQueryClient()
  const inputId = useId()
  // Photo choisie et son aperçu local (URL temporaire créée au moment du choix)
  const [selection, setSelection] = useState<{ file: File; previewUrl: string } | null>(null)
  const [localError, setLocalError] = useState<string | null>(null)

  // Libère l'URL temporaire quand la sélection change ou quand on quitte la page.
  useEffect(() => {
    if (!selection) return
    return () => URL.revokeObjectURL(selection.previewUrl)
  }, [selection])

  const select = (file: File | null) =>
    setSelection(file ? { file, previewUrl: URL.createObjectURL(file) } : null)

  const onSaved = (updated: User) => {
    queryClient.setQueryData(ME_QUERY_KEY, updated)
    select(null)
  }
  const upload = useMutation({ mutationFn: uploadPhoto, onSuccess: onSaved })
  const remove = useMutation({ mutationFn: deletePhoto, onSuccess: onSaved })
  const serverError = upload.error ?? remove.error

  // Vérification rapide côté navigateur ; l'API contrôle de toute façon le contenu réel du fichier.
  const onFileChange = (event: ChangeEvent<HTMLInputElement>) => {
    const chosen = event.target.files?.[0] ?? null
    event.target.value = ''
    upload.reset()
    if (chosen && !ACCEPTED_TYPES.includes(chosen.type)) {
      setLocalError('Format non accepté : choisissez une image JPG, PNG ou WebP.')
      return
    }
    if (chosen && chosen.size > MAX_SIZE_BYTES) {
      setLocalError('Le fichier est trop volumineux (2 Mo maximum).')
      return
    }
    setLocalError(null)
    select(chosen)
  }

  const displayedUrl = selection?.previewUrl ?? user.photoUrl
  const initials = `${user.firstName[0] ?? ''}${user.lastName[0] ?? ''}`.toUpperCase()

  return (
    <ProfileCard title="Photo">
      <div className="flex flex-col gap-4 sm:flex-row sm:items-center">
        {displayedUrl ? (
          <img
            src={displayedUrl}
            alt="Photo de profil"
            className="h-20 w-20 rounded-full border border-slate-200 object-cover"
          />
        ) : (
          <div
            aria-hidden="true"
            className="bg-brand-100 text-brand-700 flex h-20 w-20 items-center justify-center rounded-full text-xl font-bold"
          >
            {initials}
          </div>
        )}
        <div className="flex flex-wrap gap-2">
          <label
            htmlFor={inputId}
            className="inline-flex min-h-10 cursor-pointer items-center rounded-lg border border-slate-300 bg-white px-4 py-2 text-sm font-semibold text-slate-700 hover:bg-slate-50"
          >
            Choisir une photo
          </label>
          <input
            id={inputId}
            type="file"
            accept={ACCEPTED_TYPES.join(',')}
            onChange={onFileChange}
            className="sr-only"
          />
          {selection && (
            <>
              <Button isLoading={upload.isPending} onClick={() => upload.mutate(selection.file)}>
                Enregistrer la photo
              </Button>
              <Button variant="secondary" onClick={() => select(null)}>
                Annuler
              </Button>
            </>
          )}
          {!selection && user.photoUrl && (
            <Button
              variant="secondary"
              isLoading={remove.isPending}
              onClick={() => remove.mutate()}
            >
              Supprimer
            </Button>
          )}
        </div>
      </div>
      <p className="mt-3 text-xs text-slate-500">JPG, PNG ou WebP, 2 Mo maximum.</p>
      {(localError ?? serverError) && (
        <div className="mt-3">
          <Alert tone="error">{localError ?? serverError?.message}</Alert>
        </div>
      )}
    </ProfileCard>
  )
}
