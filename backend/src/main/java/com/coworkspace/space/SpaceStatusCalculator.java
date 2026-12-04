package com.coworkspace.space;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

/** Calcule le statut d'un espace à partir de ses réservations confirmées de la journée. */
public final class SpaceStatusCalculator {

    /** Période réservée [start, end) : la fin est exclue. */
    public record Slot(Instant start, Instant end) {
    }

    /** {@code until} : fin de la réservation en cours (OCCUPIED) ou début de la prochaine (RESERVED_LATER_TODAY). */
    public record Result(SpaceStatus status, Instant until) {
    }

    private SpaceStatusCalculator() {
    }

    public static Result compute(boolean active, List<Slot> todaySlots, Instant now) {
        if (!active) {
            return new Result(SpaceStatus.INACTIVE, null);
        }
        for (Slot slot : todaySlots) {
            if (!slot.start().isAfter(now) && slot.end().isAfter(now)) {
                return new Result(SpaceStatus.OCCUPIED, slot.end());
            }
        }
        return todaySlots.stream()
                .map(Slot::start)
                .filter(start -> start.isAfter(now))
                .min(Comparator.naturalOrder())
                .map(next -> new Result(SpaceStatus.RESERVED_LATER_TODAY, next))
                .orElse(new Result(SpaceStatus.FREE, null));
    }
}
