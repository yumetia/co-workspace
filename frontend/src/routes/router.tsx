import { createBrowserRouter, type RouteObject } from 'react-router'
import { AppLayout } from '../components/layout/AppLayout'
import { PendingUsersPage } from '../features/admin/PendingUsersPage'
import { ForgotPasswordPage } from '../features/auth/ForgotPasswordPage'
import { LoginPage } from '../features/auth/LoginPage'
import { RegisterPage } from '../features/auth/RegisterPage'
import { ResetPasswordPage } from '../features/auth/ResetPasswordPage'
import { VerifyEmailPage } from '../features/auth/VerifyEmailPage'
import { HomePage } from '../features/home/HomePage'
import { ProfilePage } from '../features/profile/ProfilePage'
import { ErrorPage } from './ErrorPage'
import { GuestOnly, RequireAdmin, RequireAuth } from './guards'
import { NotFoundPage } from './NotFoundPage'

/**
 * Routes de l'application (exportées pour être réutilisées dans les tests).
 * Chaque module ajoute ses pages dans la bonne zone : publique, connectée ou admin.
 */
export const routes: RouteObject[] = [
  {
    path: '/',
    element: <AppLayout />,
    errorElement: <ErrorPage />,
    children: [
      // Connexion et inscription : seulement pour les visiteurs
      {
        element: <GuestOnly />,
        children: [
          { path: 'login', element: <LoginPage /> },
          { path: 'register', element: <RegisterPage /> },
        ],
      },
      // Liens reçus par email : accessibles dans tous les cas
      { path: 'verify-email', element: <VerifyEmailPage /> },
      { path: 'forgot-password', element: <ForgotPasswordPage /> },
      { path: 'reset-password', element: <ResetPasswordPage /> },
      // Membres connectés
      {
        element: <RequireAuth />,
        children: [
          { index: true, element: <HomePage /> },
          {
            path: 'plan',
            // Chargée à la demande : Babylon.js (plusieurs Mo) n'est téléchargé que pour cette page.
            lazy: async () => ({
              Component: (await import('../features/spaces/SpacePlan')).SpacePlan,
            }),
          },
          { path: 'profile', element: <ProfilePage /> },
          {
            path: 'admin',
            element: <RequireAdmin />,
            children: [{ path: 'pending', element: <PendingUsersPage /> }],
          },
        ],
      },
      { path: '*', element: <NotFoundPage /> },
    ],
  },
]

export const router = createBrowserRouter(routes)
