package com.coworkspace.reservation;

import com.coworkspace.common.exception.BusinessException;
import java.util.Locale;

/** Onglets de « Mes réservations ». */
public enum HistoryScope {
    UPCOMING,
    PAST;

    /** Accepte {@code upcoming} / {@code past}, sans tenir compte de la casse. */
    public static HistoryScope parse(String value) {
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new BusinessException("Le paramètre scope doit valoir « upcoming » ou « past ».");
        }
    }
}
