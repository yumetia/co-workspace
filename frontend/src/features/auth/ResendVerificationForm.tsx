import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation } from '@tanstack/react-query'
import { useForm } from 'react-hook-form'
import { resendVerification } from '../../api/auth'
import { Alert } from '../../components/ui/Alert'
import { Button } from '../../components/ui/Button'
import { TextField } from '../../components/ui/TextField'
import { applyApiErrors } from '../../lib/forms'
import { emailOnlySchema, type EmailOnlyValues } from './schemas'

/** Demande un nouveau lien de confirmation (la réponse ne révèle pas si le compte existe). */
export function ResendVerificationForm() {
  const resend = useMutation({ mutationFn: resendVerification })
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors },
  } = useForm<EmailOnlyValues>({
    resolver: zodResolver(emailOnlySchema),
    defaultValues: { email: '' },
  })

  if (resend.isSuccess) {
    return <Alert tone="info">{resend.data.message}</Alert>
  }

  return (
    <form
      onSubmit={handleSubmit(({ email }) =>
        resend.mutateAsync(email).catch((error: unknown) => {
          applyApiErrors(error, setError, ['email'])
        }),
      )}
      noValidate
      className="space-y-3"
    >
      {errors.root?.server && <Alert tone="error">{errors.root.server.message}</Alert>}
      <TextField
        label="Votre email"
        type="email"
        autoComplete="email"
        error={errors.email?.message}
        {...register('email')}
      />
      <Button type="submit" variant="secondary" isLoading={resend.isPending} className="w-full">
        Recevoir un nouveau lien
      </Button>
    </form>
  )
}
