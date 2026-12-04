package com.coworkspace.space;

/** État d'un espace à l'instant présent, affiché sur le plan. */
public enum SpaceStatus {
    /** Aucune réservation en cours ni prévue d'ici la fin de la journée. */
    FREE,
    /** Une réservation est en cours. */
    OCCUPIED,
    /** Libre maintenant, mais réservé plus tard aujourd'hui. */
    RESERVED_LATER_TODAY,
    /** Désactivé par un administrateur : non réservable. */
    INACTIVE
}
