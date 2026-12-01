import { apiFetch } from './client'

/** Types et appels de l'API d'authentification (contrat : docs/api.md). */

export type Role = 'MEMBER' | 'ADMIN'
export type UserStatus = 'PENDING' | 'ACTIVE' | 'INACTIVE'

export type User = {
  id: number
  email: string
  firstName: string
  lastName: string
  phone: string | null
  photoUrl: string | null
  role: Role
  status: UserStatus
  emailVerified: boolean
  createdAt: string
}

export type AuthResponse = { token: string; expiresAt: string; user: User }
export type MessageResponse = { message: string }

export type Credentials = { email: string; password: string }
export type RegisterPayload = {
  email: string
  password: string
  firstName: string
  lastName: string
  phone: string
}

const post = <T>(path: string, body: unknown) => apiFetch<T>(path, { method: 'POST', body })

export const login = (credentials: Credentials) =>
  post<AuthResponse>('/api/auth/login', credentials)
export const getMe = () => apiFetch<User>('/api/auth/me')
export const register = (payload: RegisterPayload) =>
  post<MessageResponse>('/api/auth/register', payload)
export const verifyEmail = (token: string) =>
  post<MessageResponse>('/api/auth/verify-email', { token })
export const resendVerification = (email: string) =>
  post<MessageResponse>('/api/auth/resend-verification', { email })
export const forgotPassword = (email: string) =>
  post<MessageResponse>('/api/auth/forgot-password', { email })
export const resetPassword = (token: string, password: string) =>
  post<MessageResponse>('/api/auth/reset-password', { token, password })
