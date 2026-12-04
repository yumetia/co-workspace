package com.coworkspace.reservation.dto;

import com.coworkspace.reservation.Reservation;
import com.coworkspace.reservation.Visibility;
import java.time.Instant;

/**
 * Réservation vue dans le calendrier. Pour une réservation privée d'un autre membre,
 * le titre est remplacé par « Occupé » et le nom du membre est masqué (sauf pour un admin).
 */
public record CalendarEntryResponse(
        Long id,
        Long spaceId,
        String spaceName,
        Instant startAt,
        Instant endAt,
        String title,
        String ownerName,
        Visibility visibility,
        boolean mine) {

    public static final String HIDDEN_TITLE = "Occupé";

    public static CalendarEntryResponse from(Reservation reservation, Long viewerId, boolean viewerIsAdmin) {
        boolean mine = reservation.isOwnedBy(viewerId);
        boolean detailsVisible = mine || viewerIsAdmin || reservation.getVisibility() == Visibility.PUBLIC;
        var owner = reservation.getUser();
        return new CalendarEntryResponse(
                reservation.getId(),
                reservation.getSpace().getId(),
                reservation.getSpace().getName(),
                reservation.getStartAt(),
                reservation.getEndAt(),
                detailsVisible ? reservation.getTitle() : HIDDEN_TITLE,
                detailsVisible ? owner.getFirstName() + " " + owner.getLastName() : null,
                reservation.getVisibility(),
                mine);
    }
}
