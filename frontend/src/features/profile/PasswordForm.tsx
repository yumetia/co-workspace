import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation } from '@tanstack/react-query'
import { useForm } from 'react-hook-form'
import { ApiError } from '../../api/client'
import { changePassword } from '../../api/users'
import { Alert } from '../../components/ui/Alert'
import { Button } from '../../components/ui/Button'
import { TextField } from '../../components/ui/TextField'
import { applyApiErrors } from '../../lib/forms'
import { changePasswordSchema, type ChangePasswordValues } from '../auth/schemas'
import { ProfileCard } from './ProfileCard'

const EMPTY: ChangePasswordValues = { currentPassword: '', newPassword: '', confirmPassword: '' }

export function PasswordForm() {
  const change = useMutation({ mutationFn: changePassword })
  const {
    register,
    handleSubmit,
    setError,
    reset,
    formState: { errors },
  } = useForm<ChangePasswordValues>({
    resolver: zodResolver(changePasswordSchema),
    defaultValues: EMPTY,
  })

  const onSubmit = handleSubmit(({ currentPassword, newPassword }) =>
    change
      .mutateAsync({ currentPassword, newPassword })
      .then(() => reset(EMPTY))
      .catch((error: unknown) => {
        // « Mot de passe actuel incorrect » : l'afficher sous le bon champ
        if (
          error instanceof ApiError &&
          error.status === 400 &&
          !Object.keys(error.fieldErrors).length
        ) {
          setError('currentPassword', { type: 'server', message: error.message })
          return
        }
        applyApiErrors(error, setError, ['currentPassword', 'newPassword'])
      }),
  )

  return (
    <ProfileCard title="Mot de passe">
      <form onSubmit={onSubmit} noValidate className="space-y-4">
        {errors.root?.server && <Alert tone="error">{errors.root.server.message}</Alert>}
        {change.isSuccess && <Alert tone="success">Mot de passe modifié.</Alert>}
        <TextField
          label="Mot de passe actuel"
          type="password"
          autoComplete="current-password"
          error={errors.currentPassword?.message}
          {...register('currentPassword')}
        />
        <TextField
          label="Nouveau mot de passe"
          type="password"
          autoComplete="new-password"
          hint="8 caractères minimum, avec au moins une lettre et un chiffre."
          error={errors.newPassword?.message}
          {...register('newPassword')}
        />
        <TextField
          label="Confirmer le nouveau mot de passe"
          type="password"
          autoComplete="new-password"
          error={errors.confirmPassword?.message}
          {...register('confirmPassword')}
        />
        <Button type="submit" isLoading={change.isPending}>
          Changer le mot de passe
        </Button>
      </form>
    </ProfileCard>
  )
}
