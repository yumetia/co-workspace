package com.coworkspace.reservation.event;

import java.time.Instant;

/** Une réservation vient d'être modifiée (email de modification, issue #24). */
public record ReservationUpdatedEvent(String email, String firstName, String spaceName, String title,
                                      Instant startAt, Instant endAt) {
}
