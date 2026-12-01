package com.coworkspace.user;

/**
 * Statut d'un compte (cf. MCD).
 * PENDING : inscrit, en attente de confirmation de l'email puis de validation par un admin.
 * ACTIVE : peut se connecter. INACTIVE : désactivé par un admin.
 */
public enum UserStatus {
    PENDING,
    ACTIVE,
    INACTIVE
}
