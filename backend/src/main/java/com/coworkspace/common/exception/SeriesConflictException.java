package com.coworkspace.common.exception;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Une ou plusieurs dates d'une série récurrente sont déjà prises (409) : toute la série est refusée.
 * Les dates en conflit sont renvoyées dans la propriété {@code conflictingDates} de la réponse.
 */
public class SeriesConflictException extends ConflictException {

    private static final DateTimeFormatter DAY_MONTH = DateTimeFormatter.ofPattern("dd/MM");

    private final List<LocalDate> conflictingDates;

    public SeriesConflictException(List<LocalDate> conflictingDates) {
        super("Ces dates sont déjà prises : "
                + conflictingDates.stream().map(DAY_MONTH::format).collect(Collectors.joining(", "))
                + ". Aucune réservation n'a été créée.");
        this.conflictingDates = List.copyOf(conflictingDates);
    }

    public List<LocalDate> getConflictingDates() {
        return conflictingDates;
    }
}
