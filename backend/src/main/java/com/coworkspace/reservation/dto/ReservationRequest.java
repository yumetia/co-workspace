package com.coworkspace.reservation.dto;

import com.coworkspace.reservation.Visibility;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Créneau demandé, en heure de Paris : {@code {"date":"2026-12-07","startTime":"09:00","endTime":"11:30"}}.
 * Sans {@code visibility}, la réservation est privée.
 * Avec {@code recurrence}, la réservation est répétée chaque semaine, le même jour, aux mêmes heures.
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

        Visibility visibility,

        @Valid
        Recurrence recurrence) {

    /** {@code weeks} : nombre total d'occurrences, la première comprise (de 2 à 8). */
    public record Recurrence(
            @NotNull(message = "Le nombre de semaines est obligatoire.")
            @Min(value = 2, message = "Une série compte au moins 2 semaines.")
            @Max(value = 8, message = "Une série compte au plus 8 semaines.")
            Integer weeks) {
    }

    /** Nombre de réservations à créer : 1 sans récurrence. */
    public int occurrences() {
        return recurrence == null ? 1 : recurrence.weeks();
    }

    public Visibility visibilityOrDefault() {
        return visibility == null ? Visibility.PRIVATE : visibility;
    }
}
