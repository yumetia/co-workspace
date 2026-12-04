package com.coworkspace.reservation.event;

import java.time.Instant;

/** Une réservation vient d'être annulée (email d'annulation, issue #24). */
public record ReservationCancelledEvent(String email, String firstName, String spaceName, String title,
                                        Instant startAt, Instant endAt) {
}
