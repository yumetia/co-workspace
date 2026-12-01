import { z } from 'zod'

/**
 * Règles de validation des formulaires, identiques à celles de l'API (docs/api.md).
 * Elles évitent un aller-retour serveur, mais l'API reste la référence.
 */

const email = z
  .string()
  .trim()
  .min(1, "L'email est obligatoire.")
  .max(255, "L'email ne doit pas dépasser 255 caractères.")
  .pipe(z.email("L'email n'est pas valide."))

const newPassword = z
  .string()
  .min(8, 'Le mot de passe doit contenir entre 8 et 72 caractères.')
  .max(72, 'Le mot de passe doit contenir entre 8 et 72 caractères.')
  .regex(/\p{L}/u, 'Le mot de passe doit contenir au moins une lettre et un chiffre.')
  .regex(/\d/, 'Le mot de passe doit contenir au moins une lettre et un chiffre.')

const name = (label: string) =>
  z
    .string()
    .trim()
    .min(1, `Le ${label} est obligatoire.`)
    .max(100, `Le ${label} ne doit pas dépasser 100 caractères.`)

const phone = z
  .string()
  .trim()
  .regex(/^$|^[0-9+ .()-]{6,20}$/, "Le numéro de téléphone n'est pas valide.")

const PASSWORDS_DIFFER = 'Les mots de passe ne correspondent pas.'

export const loginSchema = z.object({
  email,
  password: z.string().min(1, 'Le mot de passe est obligatoire.'),
})

export const registerSchema = z
  .object({
    firstName: name('prénom'),
    lastName: name('nom'),
    email,
    phone,
    password: newPassword,
    confirmPassword: z.string(),
  })
  .refine((values) => values.password === values.confirmPassword, {
    message: PASSWORDS_DIFFER,
    path: ['confirmPassword'],
  })

export const emailOnlySchema = z.object({ email })

export const resetPasswordSchema = z
  .object({ password: newPassword, confirmPassword: z.string() })
  .refine((values) => values.password === values.confirmPassword, {
    message: PASSWORDS_DIFFER,
    path: ['confirmPassword'],
  })

export const profileSchema = z.object({ firstName: name('prénom'), lastName: name('nom'), phone })

export const changePasswordSchema = z
  .object({
    currentPassword: z.string().min(1, 'Le mot de passe actuel est obligatoire.'),
    newPassword,
    confirmPassword: z.string(),
  })
  .refine((values) => values.newPassword === values.confirmPassword, {
    message: PASSWORDS_DIFFER,
    path: ['confirmPassword'],
  })

export type LoginValues = z.infer<typeof loginSchema>
export type RegisterValues = z.infer<typeof registerSchema>
export type EmailOnlyValues = z.infer<typeof emailOnlySchema>
export type ResetPasswordValues = z.infer<typeof resetPasswordSchema>
export type ProfileValues = z.infer<typeof profileSchema>
export type ChangePasswordValues = z.infer<typeof changePasswordSchema>
