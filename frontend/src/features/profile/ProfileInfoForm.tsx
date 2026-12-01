import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useForm } from 'react-hook-form'
import type { User } from '../../api/auth'
import { updateProfile } from '../../api/users'
import { Alert } from '../../components/ui/Alert'
import { Button } from '../../components/ui/Button'
import { TextField } from '../../components/ui/TextField'
import { applyApiErrors } from '../../lib/forms'
import { ME_QUERY_KEY } from '../auth/authContext'
import { profileSchema, type ProfileValues } from '../auth/schemas'
import { ProfileCard } from './ProfileCard'

export function ProfileInfoForm({ user }: { user: User }) {
  const queryClient = useQueryClient()
  const update = useMutation({
    mutationFn: updateProfile,
    onSuccess: (updated) => queryClient.setQueryData(ME_QUERY_KEY, updated),
  })
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isDirty },
    reset,
  } = useForm<ProfileValues>({
    resolver: zodResolver(profileSchema),
    defaultValues: { firstName: user.firstName, lastName: user.lastName, phone: user.phone ?? '' },
  })

  const onSubmit = handleSubmit((values) =>
    update
      .mutateAsync(values)
      .then((updated) =>
        reset({
          firstName: updated.firstName,
          lastName: updated.lastName,
          phone: updated.phone ?? '',
        }),
      )
      .catch((error: unknown) => {
        applyApiErrors(error, setError, ['firstName', 'lastName', 'phone'])
      }),
  )

  return (
    <ProfileCard title="Informations">
      <form onSubmit={onSubmit} noValidate className="space-y-4">
        {errors.root?.server && <Alert tone="error">{errors.root.server.message}</Alert>}
        {update.isSuccess && !isDirty && <Alert tone="success">Profil mis à jour.</Alert>}
        <div className="grid gap-4 sm:grid-cols-2">
          <TextField
            label="Prénom"
            autoComplete="given-name"
            error={errors.firstName?.message}
            {...register('firstName')}
          />
          <TextField
            label="Nom"
            autoComplete="family-name"
            error={errors.lastName?.message}
            {...register('lastName')}
          />
        </div>
        <TextField
          label="Téléphone"
          type="tel"
          autoComplete="tel"
          error={errors.phone?.message}
          {...register('phone')}
        />
        <Button type="submit" isLoading={update.isPending} disabled={!isDirty}>
          Enregistrer
        </Button>
      </form>
    </ProfileCard>
  )
}
