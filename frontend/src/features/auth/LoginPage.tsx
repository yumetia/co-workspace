import { zodResolver } from '@hookform/resolvers/zod'
import { useForm } from 'react-hook-form'
import { Link } from 'react-router'
import { AuthCard } from '../../components/layout/AuthCard'
import { Alert } from '../../components/ui/Alert'
import { Button } from '../../components/ui/Button'
import { TextField } from '../../components/ui/TextField'
import { applyApiErrors } from '../../lib/forms'
import { useAuth } from './authContext'
import { loginSchema, type LoginValues } from './schemas'

export function LoginPage() {
  const { login } = useAuth()

  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<LoginValues>({
    resolver: zodResolver(loginSchema),
    defaultValues: { email: '', password: '' },
  })

  // Une fois connecté, GuestOnly renvoie vers la page demandée (ou l'accueil).
  const onSubmit = handleSubmit((values) =>
    login(values)
      .then(() => undefined)
      .catch((error: unknown) => {
        applyApiErrors(error, setError, ['email', 'password'])
      }),
  )

  return (
    <AuthCard
      title="Connexion"
      subtitle="Accédez à vos réservations."
      footer={
        <>
          Pas encore de compte ?{' '}
          <Link to="/register" className="text-brand-600 font-medium hover:underline">
            Créer un compte
          </Link>
        </>
      }
    >
      <form onSubmit={onSubmit} noValidate className="space-y-4">
        {errors.root?.server && <Alert tone="error">{errors.root.server.message}</Alert>}
        <TextField
          label="Email"
          type="email"
          autoComplete="email"
          error={errors.email?.message}
          {...register('email')}
        />
        <TextField
          label="Mot de passe"
          type="password"
          autoComplete="current-password"
          error={errors.password?.message}
          {...register('password')}
        />
        <div className="text-right text-sm">
          <Link to="/forgot-password" className="text-brand-600 hover:underline">
            Mot de passe oublié ?
          </Link>
        </div>
        <Button type="submit" isLoading={isSubmitting} className="w-full">
          Se connecter
        </Button>
      </form>
    </AuthCard>
  )
}
