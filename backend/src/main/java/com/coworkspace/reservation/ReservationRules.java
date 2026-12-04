package com.coworkspace.reservation;

import com.coworkspace.common.config.AppProperties;
import com.coworkspace.common.exception.BusinessException;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import org.springframework.stereotype.Component;

/**
 * Règles d'un créneau réservable, exprimées en heure de Paris :
 * du lundi au vendredi, de 8h à 20h, au quart d'heure près, jamais dans le passé, 30 jours à l'avance au plus.
 * Une réservation tient toujours dans une seule journée : la requête donne une date et deux heures.
 */
@Component
public class ReservationRules {

    static final LocalTime OPENING = LocalTime.of(8, 0);
    static final LocalTime CLOSING = LocalTime.of(20, 0);
    static final int MAX_DAYS_IN_ADVANCE = 30;

    static final String END_BEFORE_START = "L'heure de fin doit être après l'heure de début.";
    static final String NOT_QUARTER_HOUR = "Les horaires doivent être des quarts d'heure (ex. 9h00, 9h15, 9h30, 9h45).";
    static final String WEEKEND = "L'espace de coworking est fermé le week-end : choisissez un jour du lundi au vendredi.";
    static final String OUTSIDE_OPENING_HOURS = "Les réservations sont possibles de 8h à 20h.";
    static final String IN_THE_PAST = "Ce créneau est déjà passé.";
    static final String TOO_FAR = "Les réservations sont possibles " + MAX_DAYS_IN_ADVANCE + " jours à l'avance au maximum.";

    /** Période validée, convertie en instants UTC. */
    public record Period(Instant start, Instant end) {
    }

    private final Clock clock;
    private final ZoneId zone;

    public ReservationRules(Clock clock, AppProperties properties) {
        this.clock = clock;
        this.zone = properties.zoneId();
    }

    public Period validate(LocalDate date, LocalTime start, LocalTime end) {
        return validate(date, start, end, true);
    }

    /**
     * @param checkAdvanceLimit false pour les occurrences suivantes d'une série récurrente :
     *                          seule la première doit tomber dans les 30 jours.
     */
    public Period validate(LocalDate date, LocalTime start, LocalTime end, boolean checkAdvanceLimit) {
        if (!end.isAfter(start)) {
            throw new BusinessException(END_BEFORE_START);
        }
        if (!isQuarterHour(start) || !isQuarterHour(end)) {
            throw new BusinessException(NOT_QUARTER_HOUR);
        }
        if (date.getDayOfWeek() == DayOfWeek.SATURDAY || date.getDayOfWeek() == DayOfWeek.SUNDAY) {
            throw new BusinessException(WEEKEND);
        }
        if (start.isBefore(OPENING) || end.isAfter(CLOSING)) {
            throw new BusinessException(OUTSIDE_OPENING_HOURS);
        }
        Instant startAt = date.atTime(start).atZone(zone).toInstant();
        Instant endAt = date.atTime(end).atZone(zone).toInstant();
        if (!startAt.isAfter(clock.instant())) {
            throw new BusinessException(IN_THE_PAST);
        }
        if (checkAdvanceLimit && date.isAfter(LocalDate.now(clock.withZone(zone)).plusDays(MAX_DAYS_IN_ADVANCE))) {
            throw new BusinessException(TOO_FAR);
        }
        return new Period(startAt, endAt);
    }

    private static boolean isQuarterHour(LocalTime time) {
        return time.getMinute() % 15 == 0 && time.getSecond() == 0 && time.getNano() == 0;
    }
}
