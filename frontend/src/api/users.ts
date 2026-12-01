import type { User, UserStatus } from './auth'
import { apiFetch } from './client'

/** Profil de l'utilisateur connecté et gestion des membres par un admin (contrat : docs/api.md). */

export type ProfilePayload = { firstName: string; lastName: string; phone: string }
export type PasswordChangePayload = { currentPassword: string; newPassword: string }

export const updateProfile = (payload: ProfilePayload) =>
  apiFetch<User>('/api/users/me', { method: 'PUT', body: payload })

export const changePassword = (payload: PasswordChangePayload) =>
  apiFetch<void>('/api/users/me/password', { method: 'PUT', body: payload })

export function uploadPhoto(file: File): Promise<User> {
  const body = new FormData()
  body.append('file', file)
  return apiFetch<User>('/api/users/me/photo', { method: 'POST', body })
}

export const deletePhoto = () => apiFetch<User>('/api/users/me/photo', { method: 'DELETE' })

export const listUsers = (status?: UserStatus) =>
  apiFetch<User[]>(status ? `/api/admin/users?status=${status}` : '/api/admin/users')

export const approveUser = (id: number) =>
  apiFetch<User>(`/api/admin/users/${id}/approve`, { method: 'POST' })
