import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation } from '@tanstack/react-query'
import { useForm } from 'react-hook-form'
import { Link } from 'react-router'
import { forgotPassword } from '../../api/auth'
import { AuthCard } from '../../components/layout/AuthCard'
import { Alert } from '../../components/ui/Alert'
import { Button } from '../../components/ui/Button'
import { TextField } from '../../components/ui/TextField'
import { applyApiErrors } from '../../lib/forms'
import { emailOnlySchema, type EmailOnlyValues } from './schemas'

export function ForgotPasswordPage() {
  const request = useMutation({ mutationFn: forgotPassword })
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors },
  } = useForm<EmailOnlyValues>({
    resolver: zodResolver(emailOnlySchema),
    defaultValues: { email: '' },
  })

  const backToLogin = (
    <Link to="/login" className="text-brand-600 font-medium hover:underline">
      Retour à la connexion
    </Link>
  )

  if (request.isSuccess) {
    return (
      <AuthCard title="Vérifiez vos emails" footer={backToLogin}>
        <Alert tone="info">{request.data.message}</Alert>
        <p className="mt-4 text-sm text-slate-600">Le lien est valable 1 heure.</p>
      </AuthCard>
    )
  }

  return (
    <AuthCard
      title="Mot de passe oublié"
      subtitle="Recevez un lien pour choisir un nouveau mot de passe."
      footer={backToLogin}
    >
      <form
        onSubmit={handleSubmit(({ email }) =>
          request.mutateAsync(email).catch((error: unknown) => {
            applyApiErrors(error, setError, ['email'])
          }),
        )}
        noValidate
        className="space-y-4"
      >
        {errors.root?.server && <Alert tone="error">{errors.root.server.message}</Alert>}
        <TextField
          label="Email"
          type="email"
          autoComplete="email"
          error={errors.email?.message}
          {...register('email')}
        />
        <Button type="submit" isLoading={request.isPending} className="w-full">
          Envoyer le lien
        </Button>
      </form>
    </AuthCard>
  )
}
