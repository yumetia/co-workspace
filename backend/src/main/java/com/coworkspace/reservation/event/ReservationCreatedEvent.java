package com.coworkspace.reservation.event;

import java.time.Instant;

/** Une réservation vient d'être créée (envoi de l'email de confirmation, issue #24). */
public record ReservationCreatedEvent(String email, String firstName, String spaceName, String title,
                                      Instant startAt, Instant endAt) {
}
