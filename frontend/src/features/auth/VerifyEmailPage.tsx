import { useMutation } from '@tanstack/react-query'
import { useEffect, useRef } from 'react'
import { Link, useSearchParams } from 'react-router'
import { verifyEmail } from '../../api/auth'
import { AuthCard } from '../../components/layout/AuthCard'
import { Alert } from '../../components/ui/Alert'
import { PageLoader } from '../../components/ui/PageLoader'
import { ResendVerificationForm } from './ResendVerificationForm'

/** Ouverte depuis le lien reçu par email : confirme l'adresse automatiquement. */
export function VerifyEmailPage() {
  const [searchParams] = useSearchParams()
  const token = searchParams.get('token')
  const { mutate, isSuccess, isError, data, error } = useMutation({ mutationFn: verifyEmail })

  // Le lien est à usage unique : un second appel (ex. double exécution des effets
  // en mode strict de React) afficherait « lien invalide » alors que la confirmation a réussi.
  const alreadySent = useRef(false)
  useEffect(() => {
    if (token && !alreadySent.current) {
      alreadySent.current = true
      mutate(token)
    }
  }, [token, mutate])

  if (isSuccess) {
    return (
      <AuthCard title="Email confirmé">
        <Alert tone="success">{data.message}</Alert>
        <p className="mt-4 text-sm text-slate-600">
          Vous recevrez un email dès que votre compte sera validé.
        </p>
        <Link to="/login" className="text-brand-600 mt-6 inline-block font-medium hover:underline">
          Aller à la connexion
        </Link>
      </AuthCard>
    )
  }

  if (token && !isError) {
    return <PageLoader />
  }

  return (
    <AuthCard title="Lien invalide">
      <Alert tone="error">
        {error?.message ?? 'Ce lien est incomplet. Utilisez le lien reçu par email.'}
      </Alert>
      <p className="mt-4 mb-3 text-sm text-slate-600">
        Saisissez votre email pour recevoir un nouveau lien de confirmation.
      </p>
      <ResendVerificationForm />
    </AuthCard>
  )
}
