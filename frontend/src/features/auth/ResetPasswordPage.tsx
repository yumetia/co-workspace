import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation } from '@tanstack/react-query'
import { useForm } from 'react-hook-form'
import { Link, useSearchParams } from 'react-router'
import { resetPassword } from '../../api/auth'
import { AuthCard } from '../../components/layout/AuthCard'
import { Alert } from '../../components/ui/Alert'
import { Button } from '../../components/ui/Button'
import { TextField } from '../../components/ui/TextField'
import { applyApiErrors } from '../../lib/forms'
import { resetPasswordSchema, type ResetPasswordValues } from './schemas'

/** Ouverte depuis le lien reçu par email : choix d'un nouveau mot de passe. */
export function ResetPasswordPage() {
  const [searchParams] = useSearchParams()
  const token = searchParams.get('token')
  const reset = useMutation({
    mutationFn: (password: string) => resetPassword(token ?? '', password),
  })
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors },
  } = useForm<ResetPasswordValues>({
    resolver: zodResolver(resetPasswordSchema),
    defaultValues: { password: '', confirmPassword: '' },
  })

  if (!token) {
    return (
      <AuthCard title="Lien incomplet">
        <Alert tone="error">Utilisez le lien reçu par email.</Alert>
        <Link
          to="/forgot-password"
          className="text-brand-600 mt-6 inline-block font-medium hover:underline"
        >
          Demander un nouveau lien
        </Link>
      </AuthCard>
    )
  }

  if (reset.isSuccess) {
    return (
      <AuthCard title="Mot de passe modifié">
        <Alert tone="success">{reset.data.message}</Alert>
        <Link to="/login" className="text-brand-600 mt-6 inline-block font-medium hover:underline">
          Se connecter
        </Link>
      </AuthCard>
    )
  }

  return (
    <AuthCard
      title="Nouveau mot de passe"
      footer={
        <Link to="/forgot-password" className="text-brand-600 font-medium hover:underline">
          Demander un nouveau lien
        </Link>
      }
    >
      <form
        onSubmit={handleSubmit(({ password }) =>
          reset.mutateAsync(password).catch((error: unknown) => {
            applyApiErrors(error, setError, ['password'])
          }),
        )}
        noValidate
        className="space-y-4"
      >
        {errors.root?.server && <Alert tone="error">{errors.root.server.message}</Alert>}
        <TextField
          label="Nouveau mot de passe"
          type="password"
          autoComplete="new-password"
          hint="8 caractères minimum, avec au moins une lettre et un chiffre."
          error={errors.password?.message}
          {...register('password')}
        />
        <TextField
          label="Confirmer le mot de passe"
          type="password"
          autoComplete="new-password"
          error={errors.confirmPassword?.message}
          {...register('confirmPassword')}
        />
        <Button type="submit" isLoading={reset.isPending} className="w-full">
          Enregistrer
        </Button>
      </form>
    </AuthCard>
  )
}
