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

## Espaces et équipements

Accès : membre connecté (sinon 401). Les données de référence (50 postes, 4 salles, 8 équipements) sont créées par Flyway.

### `SpaceResponse`
```json
{
  "id": 51,
  "name": "Salle Atlas",
  "type": "MEETING_ROOM",
  "capacity": 4,
  "description": "Petite salle pour les points rapides et les appels.",
  "active": true,
  "plan": { "x": 860, "y": 40, "w": 300, "h": 140 },
  "equipments": [{ "id": 5, "name": "Écran TV", "icon": "tv" }]
}
```
- `type` vaut `DESK` (poste en open space) ou `MEETING_ROOM`.
- `plan` : position et taille sur le plan, dans un repère de 1200 × 700.
- `active` : `false` pour un espace désactivé par un admin (affiché, mais non réservable).
- `equipments` : triés par nom.

### `SpaceStatusResponse`
```json
{ "spaceId": 51, "status": "OCCUPIED", "until": "2026-12-04T11:30:00Z" }
```
| `status` | Signification | `until` |
|---|---|---|
| `FREE` | Libre maintenant et pour le reste de la journée | `null` |
| `OCCUPIED` | Une réservation est en cours | fin de la réservation en cours |
| `RESERVED_LATER_TODAY` | Libre maintenant, réservé plus tard aujourd'hui (heure de Paris) | début de la prochaine réservation |
| `INACTIVE` | Désactivé par un admin | `null` |

### Endpoints

| Méthode | Route | Accès | Réponse | Erreurs |
|---|---|---|---|---|
| GET | `/api/spaces?type=&equipment=&minCapacity=` | connecté | 200 `SpaceResponse[]`, triés par nom, inactifs compris | 400 paramètre invalide |
| GET | `/api/spaces/{id}` | connecté | 200 `SpaceResponse` | 404 |
| GET | `/api/spaces/status` | connecté | 200 `SpaceStatusResponse[]` (un par espace) | — |
| GET | `/api/equipments` | connecté | 200 `[{id, name, icon}]`, triés par nom | — |

Filtres de `/api/spaces`, tous facultatifs et combinables :
- `type` : `DESK` ou `MEETING_ROOM` ;
- `equipment` : identifiant d'équipement, répétable (`?equipment=4&equipment=7`). L'espace doit avoir **tous** les équipements demandés ;
- `minCapacity` : nombre de places minimum.

---

## Réservations

### Règles (heure de Paris)
| Règle | `detail` en cas de refus (400) |
|---|---|
| Fin après le début | L'heure de fin doit être après l'heure de début. |
| Horaires au quart d'heure | Les horaires doivent être des quarts d'heure (ex. 9h00, 9h15, 9h30, 9h45). |
| Du lundi au vendredi | L'espace de coworking est fermé le week-end : choisissez un jour du lundi au vendredi. |
| De 8h à 20h (19h45 → 20h00 accepté) | Les réservations sont possibles de 8h à 20h. |
| Pas dans le passé (un créneau déjà commencé est refusé) | Ce créneau est déjà passé. |
| 30 jours à l'avance au maximum | Les réservations sont possibles 30 jours à l'avance au maximum. |
| Espace actif | Cet espace n'est pas disponible à la réservation. |

Une réservation tient toujours dans **une seule journée** : la requête donne une date et deux heures.

**Conflit** : si l'espace est déjà réservé sur une partie du créneau → **409** « Ce créneau est déjà réservé pour Salle Atlas. ». Deux créneaux bout à bout (9h-11h puis 11h-12h) ne sont pas en conflit. La base de données refuse elle aussi tout chevauchement : deux demandes simultanées ne peuvent pas réussir toutes les deux.

### `ReservationRequest`
```json
{ "spaceId": 51, "date": "2026-12-07", "startTime": "09:00", "endTime": "11:30", "title": "Point équipe", "visibility": "PUBLIC" }
```
- `date` (`AAAA-MM-JJ`), `startTime` et `endTime` (`HH:mm`) : **heure de Paris**.
- `title` : obligatoire, 120 caractères maximum.
- `visibility` : `PRIVATE` (par défaut si absent) ou `PUBLIC`.
- `recurrence` (facultatif) : `{ "weeks": 4 }` répète la réservation **chaque semaine**, le même jour et aux mêmes heures. `weeks` est le nombre total d'occurrences, la première comprise (de 2 à 8).

### `ReservationResponse`
```json
{
  "id": 3,
  "space": { "id": 51, "name": "Salle Atlas", "type": "MEETING_ROOM" },
  "title": "Point équipe",
  "visibility": "PUBLIC",
  "startAt": "2026-12-07T08:00:00Z",
  "endAt": "2026-12-07T10:30:00Z",
  "status": "CONFIRMED",
  "seriesId": null,
  "owner": { "id": 12, "firstName": "Alice", "lastName": "Martin" }
}
```
`startAt` / `endAt` sont en **UTC** : les afficher avec le fuseau `Europe/Paris`. `status` vaut `CONFIRMED` ou `CANCELLED`. `seriesId` identifie la série récurrente (`null` pour une réservation simple).

### Endpoints

| Méthode | Route | Accès | Corps | Réponse | Erreurs |
|---|---|---|---|---|---|
| POST | `/api/reservations` | connecté | `ReservationRequest` | 201 `ReservationResponse[]` (un élément, ou une par occurrence d'une série) | 400, 404 espace, 409 |
| GET | `/api/reservations?from=&to=&spaceId=` | connecté | — | 200 `CalendarEntryResponse[]` | 400 période invalide |
| GET | `/api/reservations/me?scope=upcoming\|past` | connecté | — | 200 `ReservationResponse[]` | 400 scope invalide |
| GET | `/api/reservations/{id}` | propriétaire ou admin | — | 200 `ReservationResponse` | 403, 404 |
| PUT | `/api/reservations/{id}` | propriétaire ou admin | `ReservationRequest` | 200 `ReservationResponse` | 400, 403, 404, 409 |
| DELETE | `/api/reservations/{id}` | propriétaire ou admin | — | 204 (la réservation passe en `CANCELLED`, elle reste dans l'historique) | 400, 403, 404, 409 |
| DELETE | `/api/reservations/series/{id}` | propriétaire ou admin | — | 204 (annule les occurrences **pas encore commencées** ; les passées restent dans l'historique) | 403, 404, 409 plus rien à annuler |

Refus spécifiques à la modification et à l'annulation :
| Situation | Code | `detail` |
|---|---|---|
| Réservation d'un autre membre | 403 | Vous ne pouvez gérer que vos propres réservations. |
| Déjà annulée | 409 | Cette réservation est déjà annulée. |
| Déjà commencée ou passée | 400 | Une réservation passée ou en cours ne peut plus être modifiée / annulée. |

Modifier ou annuler une occurrence (`PUT` / `DELETE /api/reservations/{id}`) ne touche pas aux autres occurrences de la série.

### Réservation récurrente
- Seule la **première** occurrence doit tomber dans les 30 jours ; la série peut ensuite durer jusqu'à 8 semaines. Toutes les autres règles s'appliquent à chaque occurrence.
- **Tout ou rien** : si une seule date est déjà prise, aucune réservation n'est créée. Réponse 409 avec la liste des dates en conflit :
```json
{
  "status": 409,
  "title": "Conflict",
  "detail": "Ces dates sont déjà prises : 22/12, 05/01. Aucune réservation n'a été créée.",
  "conflictingDates": ["2026-12-22", "2027-01-05"]
}
```

### Calendrier : `GET /api/reservations?from=&to=&spaceId=`
- `from` (inclus) et `to` (exclu) : dates `AAAA-MM-JJ` en heure de Paris, de 1 à 31 jours (ex. une semaine : `from=2026-12-07&to=2026-12-14`).
- `spaceId` (facultatif) : un seul espace.
- Seules les réservations confirmées sont renvoyées, triées par début.

`CalendarEntryResponse` :
```json
{
  "id": 3, "spaceId": 51, "spaceName": "Salle Atlas",
  "startAt": "2026-12-07T08:00:00Z", "endAt": "2026-12-07T09:00:00Z",
  "title": "Occupé", "ownerName": null, "visibility": "PRIVATE", "mine": false
}
```
**Confidentialité** : pour une réservation **privée** d'un autre membre, `title` vaut « Occupé » et `ownerName` vaut `null`. Le propriétaire et les admins voient toujours le titre et le nom. Pour une réservation publique, tout le monde les voit.

### Mes réservations : `GET /api/reservations/me?scope=`
| `scope` | Contenu | Ordre |
|---|---|---|
| `upcoming` (par défaut) | confirmées, pas encore terminées (en cours comprises) | de la plus proche à la plus lointaine |
| `past` | terminées **ou annulées** (historique, avec leur `status`) | de la plus récente à la plus ancienne |

---

## Autres modules
Les endpoints de la recherche et de l'administration seront ajoutés ici par chaque module.
