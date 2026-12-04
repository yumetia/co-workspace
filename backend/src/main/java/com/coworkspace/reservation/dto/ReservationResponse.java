package com.coworkspace.reservation.dto;

import com.coworkspace.reservation.Reservation;
import com.coworkspace.reservation.ReservationStatus;
import com.coworkspace.reservation.Visibility;
import com.coworkspace.space.SpaceType;
import java.time.Instant;

/** Réservation vue par son propriétaire ou par un admin (titre toujours visible). */
public record ReservationResponse(
        Long id,
        SpaceSummary space,
        String title,
        Visibility visibility,
        Instant startAt,
        Instant endAt,
        ReservationStatus status,
        Long seriesId,
        Owner owner) {

    public record SpaceSummary(Long id, String name, SpaceType type) {
    }

    public record Owner(Long id, String firstName, String lastName) {
    }

    public static ReservationResponse from(Reservation reservation) {
        var space = reservation.getSpace();
        var user = reservation.getUser();
        return new ReservationResponse(
                reservation.getId(),
                new SpaceSummary(space.getId(), space.getName(), space.getType()),
                reservation.getTitle(),
                reservation.getVisibility(),
                reservation.getStartAt(),
                reservation.getEndAt(),
                reservation.getStatus(),
                reservation.getSeries() == null ? null : reservation.getSeries().getId(),
                new Owner(user.getId(), user.getFirstName(), user.getLastName()));
    }
}
