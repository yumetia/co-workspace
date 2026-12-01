import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { approveUser, listUsers } from '../../api/users'
import { Alert } from '../../components/ui/Alert'
import { Button } from '../../components/ui/Button'
import { PageLoader } from '../../components/ui/PageLoader'

const PENDING_USERS_KEY = ['admin', 'users', 'PENDING'] as const

/** Validation manuelle des inscriptions (version minimale, enrichie par l'espace admin). */
export function PendingUsersPage() {
  const queryClient = useQueryClient()
  const pending = useQuery({ queryKey: PENDING_USERS_KEY, queryFn: () => listUsers('PENDING') })
  const approve = useMutation({
    mutationFn: approveUser,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: PENDING_USERS_KEY }),
  })

  return (
    <section className="space-y-6">
      <header>
        <h1 className="text-2xl font-bold">Inscriptions en attente</h1>
        <p className="mt-1 text-sm text-slate-600">
          Un compte peut être validé une fois que le membre a confirmé son adresse email.
        </p>
      </header>

      {approve.isError && <Alert tone="error">{approve.error.message}</Alert>}
      {pending.isPending && <PageLoader />}
      {pending.isError && <Alert tone="error">{pending.error.message}</Alert>}
      {pending.data?.length === 0 && <Alert tone="info">Aucune inscription en attente.</Alert>}

      {pending.data && pending.data.length > 0 && (
        <ul className="divide-y divide-slate-200 rounded-2xl border border-slate-200 bg-white">
          {pending.data.map((user) => {
            const isApproving = approve.isPending && approve.variables === user.id
            return (
              <li
                key={user.id}
                className="flex flex-col gap-3 p-4 sm:flex-row sm:items-center sm:justify-between"
              >
                <div>
                  <p className="font-medium">
                    {user.firstName} {user.lastName}
                  </p>
                  <p className="text-sm text-slate-600">{user.email}</p>
                  <p className="mt-1 text-xs text-slate-500">
                    Inscrit le {new Date(user.createdAt).toLocaleDateString('fr-FR')} ·{' '}
                    {user.emailVerified ? 'email confirmé' : 'email non confirmé'}
                  </p>
                </div>
                <Button
                  onClick={() => approve.mutate(user.id)}
                  isLoading={isApproving}
                  disabled={!user.emailVerified || (approve.isPending && !isApproving)}
                  aria-label={`Valider le compte de ${user.firstName} ${user.lastName}`}
                >
                  Valider
                </Button>
              </li>
            )
          })}
        </ul>
      )}
    </section>
  )
}
