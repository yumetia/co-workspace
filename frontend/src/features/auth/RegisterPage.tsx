import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation } from '@tanstack/react-query'
import { useForm } from 'react-hook-form'
import { Link } from 'react-router'
import { register as registerRequest } from '../../api/auth'
import { AuthCard } from '../../components/layout/AuthCard'
import { Alert } from '../../components/ui/Alert'
import { Button } from '../../components/ui/Button'
import { TextField } from '../../components/ui/TextField'
import { applyApiErrors } from '../../lib/forms'
import { registerSchema, type RegisterValues } from './schemas'

const SERVER_FIELDS = ['email', 'password', 'firstName', 'lastName', 'phone'] as const

export function RegisterPage() {
  const signUp = useMutation({ mutationFn: registerRequest })
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors },
  } = useForm<RegisterValues>({
    resolver: zodResolver(registerSchema),
    defaultValues: {
      firstName: '',
      lastName: '',
      email: '',
      phone: '',
      password: '',
      confirmPassword: '',
    },
  })

  const onSubmit = handleSubmit(({ confirmPassword: _confirmation, ...payload }) =>
    signUp.mutateAsync(payload).catch((error: unknown) => {
      applyApiErrors(error, setError, SERVER_FIELDS)
    }),
  )

  if (signUp.isSuccess) {
    return (
      <AuthCard title="Vérifiez vos emails">
        <Alert tone="success">{signUp.data.message}</Alert>
        <p className="mt-4 text-sm text-slate-600">
          Cliquez sur le lien reçu pour confirmer votre adresse. Un administrateur validera ensuite
          votre compte.
        </p>
        <Link to="/login" className="text-brand-600 mt-6 inline-block font-medium hover:underline">
          Retour à la connexion
        </Link>
      </AuthCard>
    )
  }

  return (
    <AuthCard
      title="Créer un compte"
      subtitle="Rejoignez l'espace de coworking."
      footer={
        <>
          Déjà inscrit ?{' '}
          <Link to="/login" className="text-brand-600 font-medium hover:underline">
            Se connecter
          </Link>
        </>
      }
    >
      <form onSubmit={onSubmit} noValidate className="space-y-4">
        {errors.root?.server && <Alert tone="error">{errors.root.server.message}</Alert>}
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
          label="Email"
          type="email"
          autoComplete="email"
          error={errors.email?.message}
          {...register('email')}
        />
        <TextField
          label="Téléphone (facultatif)"
          type="tel"
          autoComplete="tel"
          error={errors.phone?.message}
          {...register('phone')}
        />
        <TextField
          label="Mot de passe"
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
        <Button type="submit" isLoading={signUp.isPending} className="w-full">
          Créer mon compte
        </Button>
      </form>
    </AuthCard>
  )
}
