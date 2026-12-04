package com.coworkspace.reservation.dto;

import com.coworkspace.reservation.Visibility;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Créneau demandé, en heure de Paris : {@code {"date":"2026-12-07","startTime":"09:00","endTime":"11:30"}}.
 * Sans {@code visibility}, la réservation est privée.
 */
public record ReservationRequest(
        @NotNull(message = "L'espace est obligatoire.")
        Long spaceId,

        @NotNull(message = "La date est obligatoire.")
        LocalDate date,

        @NotNull(message = "L'heure de début est obligatoire.")
        LocalTime startTime,

        @NotNull(message = "L'heure de fin est obligatoire.")
        LocalTime endTime,

        @NotBlank(message = "Le titre est obligatoire.")
        @Size(max = 120, message = "Le titre ne doit pas dépasser 120 caractères.")
        String title,

        Visibility visibility) {

    public Visibility visibilityOrDefault() {
        return visibility == null ? Visibility.PRIVATE : visibility;
    }
}
