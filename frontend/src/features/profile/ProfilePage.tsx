import { useAuth } from '../auth/authContext'
import { PasswordForm } from './PasswordForm'
import { PhotoSection } from './PhotoSection'
import { ProfileInfoForm } from './ProfileInfoForm'

export function ProfilePage() {
  const { user } = useAuth()
  if (!user) return null

  return (
    <div className="mx-auto max-w-2xl space-y-6">
      <header>
        <h1 className="text-2xl font-bold">Mon profil</h1>
        <p className="mt-1 text-sm text-slate-600">{user.email}</p>
      </header>
      <PhotoSection user={user} />
      <ProfileInfoForm user={user} />
      <PasswordForm />
    </div>
  )
}
