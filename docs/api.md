# API REST — CoWork'Space

Contrat d'interface entre le frontend et le backend. **Toute modification d'un endpoint doit mettre à jour ce document dans la même Pull Request.**

- Préfixe : `/api` (en développement, le proxy Vite redirige `/api` vers `http://localhost:8080`).
- Format : JSON (`Content-Type: application/json`), sauf l'envoi de photo (`multipart/form-data`).
- Authentification : en-tête `Authorization: Bearer <jeton>` (JWT reçu à la connexion, valable 8 h).
- Documentation interactive : http://localhost:8080/swagger-ui.html

## Format des erreurs

Toutes les erreurs suivent le format ProblemDetail (RFC 9457) :

```json
{
  "status": 400,
  "title": "Bad Request",
  "detail": "Certains champs sont invalides.",
  "errors": { "email": "L'email n'est pas valide." }
}
```

- `detail` : message en français, affichable tel quel à l'utilisateur.
- `errors` : présent seulement pour les erreurs de validation (400). La clé est le nom du champ.

| Code | Signification |
|---|---|
| 400 | Données invalides, ou règle métier non respectée |
| 401 | Non connecté, jeton invalide ou expiré, identifiants incorrects |
| 403 | Connecté mais action interdite (rôle, compte en attente…) |
| 404 | Ressource introuvable |
| 409 | Conflit avec les données existantes (email déjà utilisé…) |
| 413 | Fichier trop volumineux |

---

## Authentification

### Règles des champs
| Champ | Règle |
|---|---|
| `email` | obligatoire, format email, 255 caractères maximum. Insensible à la casse. |
| `password` | de 8 à 72 caractères, avec au moins une lettre et un chiffre |
| `firstName`, `lastName` | obligatoires, 100 caractères maximum |
| `phone` | facultatif ; chiffres, espaces et `+ . ( ) -`, de 6 à 20 caractères |

### Cycle de vie d'un compte
```
inscription ──► PENDING (email non vérifié)
                  │ clic sur le lien reçu par email
                  ▼
               PENDING (email vérifié) ──► validation par un admin ──► ACTIVE
                                                                         │ ▲
                                                     désactivation admin ▼ │ réactivation
                                                                       INACTIVE
```
Seuls les comptes `ACTIVE` peuvent se connecter.

### `UserResponse`
```json
{
  "id": 12,
  "email": "alice@coworkspace.local",
  "firstName": "Alice",
  "lastName": "Martin",
  "phone": "06 12 34 56 78",
  "photoUrl": "/api/uploads/photos/1f0c….jpg",
  "role": "MEMBER",
  "status": "ACTIVE",
  "emailVerified": true,
  "createdAt": "2026-12-01T09:30:00Z"
}
```
`role` vaut `MEMBER` ou `ADMIN`. `status` vaut `PENDING`, `ACTIVE` ou `INACTIVE`. `phone` et `photoUrl` peuvent être `null`.

### Endpoints

| Méthode | Route | Accès | Corps | Réponse | Erreurs |
|---|---|---|---|---|---|
| POST | `/api/auth/register` | public | `{email, password, firstName, lastName, phone?}` | 201 `{message}` | 400, 409 email déjà utilisé |
| POST | `/api/auth/verify-email` | public | `{token}` | 200 `{message}` | 400 lien invalide ou expiré |
| POST | `/api/auth/resend-verification` | public | `{email}` | 200 `{message}` (toujours) | 400 |
| POST | `/api/auth/login` | public | `{email, password}` | 200 `AuthResponse` | 401, 403 |
| POST | `/api/auth/forgot-password` | public | `{email}` | 200 `{message}` (toujours) | 400 |
| POST | `/api/auth/reset-password` | public | `{token, password}` | 200 `{message}` | 400 lien invalide ou expiré |
| GET | `/api/auth/me` | connecté | — | 200 `UserResponse` | 401 |
| PUT | `/api/users/me` | connecté | `{firstName, lastName, phone?}` | 200 `UserResponse` | 400 |
| PUT | `/api/users/me/password` | connecté | `{currentPassword, newPassword}` | 204 | 400 mot de passe actuel incorrect |
| POST | `/api/users/me/photo` | connecté | multipart, champ `file` (JPG, PNG ou WebP, 2 Mo max) | 200 `UserResponse` | 400 format, 413 taille |
| DELETE | `/api/users/me/photo` | connecté | — | 200 `UserResponse` | — |
| GET | `/api/admin/users?status=PENDING` | admin | — | 200 `UserResponse[]` | 403 |
| POST | `/api/admin/users/{id}/approve` | admin | — | 200 `UserResponse` | 404, 409 email non vérifié ou compte déjà validé |

`AuthResponse` :
```json
{ "token": "eyJhbGciOi…", "expiresAt": "2026-12-01T17:30:00Z", "user": { "…": "UserResponse" } }
```

### Messages de refus à la connexion
| Situation | Code | `detail` |
|---|---|---|
| Email inconnu ou mauvais mot de passe | 401 | Email ou mot de passe incorrect. |
| Email pas encore confirmé | 403 | Veuillez confirmer votre adresse email avant de vous connecter. |
| Email confirmé, compte pas encore validé | 403 | Votre compte est en attente de validation par un administrateur. |
| Compte désactivé | 403 | Votre compte a été désactivé. Contactez l'accueil. |

### Sécurité
- Mots de passe hashés en BCrypt, jamais renvoyés par l'API.
- Liens envoyés par email : usage unique, valables 24 h (confirmation) ou 1 h (réinitialisation).
- `resend-verification` et `forgot-password` répondent toujours la même chose, pour ne pas révéler si un compte existe.
- Un compte désactivé est refusé immédiatement, même avec un jeton encore valide.

### Comptes de démonstration (profil `dev`)
| Email | Mot de passe | Rôle | Statut |
|---|---|---|---|
| `admin@coworkspace.local` | `Admin123!` | ADMIN | ACTIVE |
| `alice@coworkspace.local` | `Member123!` | MEMBER | ACTIVE |
| `bob@coworkspace.local` | `Member123!` | MEMBER | ACTIVE |
| `charlie@coworkspace.local` | `Member123!` | MEMBER | PENDING (email vérifié, à valider) |

---

## Autres modules
Les endpoints des espaces, réservations, recherche et administration seront ajoutés ici par chaque module.
