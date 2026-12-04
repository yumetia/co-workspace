package com.coworkspace.reservation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.coworkspace.common.config.AppProperties;
import com.coworkspace.common.exception.BusinessException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class ReservationRulesTest {

    /** Lundi 7 janvier 2030, 10h00 à Paris (9h00 UTC). */
    private static final Clock NOW = Clock.fixed(Instant.parse("2030-01-07T09:00:00Z"), ZoneId.of("UTC"));
    private static final LocalDate MONDAY = LocalDate.of(2030, 1, 7);
    private static final LocalDate NEXT_MONDAY = MONDAY.plusWeeks(1);

    private final ReservationRules rules = new ReservationRules(NOW, parisProperties());

    private static AppProperties parisProperties() {
        AppProperties properties = mock(AppProperties.class);
        when(properties.zoneId()).thenReturn(ZoneId.of("Europe/Paris"));
        return properties;
    }

    private static LocalTime t(String time) {
        return LocalTime.parse(time);
    }

    private void assertRejected(LocalDate date, String start, String end, String message) {
        assertThatThrownBy(() -> rules.validate(date, t(start), t(end)))
                .isInstanceOf(BusinessException.class)
                .hasMessage(message);
    }

    @Test
    void periodIsConvertedFromParisTime() {
        var period = rules.validate(NEXT_MONDAY, t("09:00"), t("11:30"));

        assertThat(period.start()).isEqualTo(Instant.parse("2030-01-14T08:00:00Z"));
        assertThat(period.end()).isEqualTo(Instant.parse("2030-01-14T10:30:00Z"));
    }

    @Test
    void openingHoursBoundariesAreAccepted() {
        rules.validate(NEXT_MONDAY, t("08:00"), t("08:15"));
        rules.validate(NEXT_MONDAY, t("19:45"), t("20:00"));
    }

    @Test
    void slotOutsideOpeningHoursIsRejected() {
        assertRejected(NEXT_MONDAY, "07:45", "09:00", ReservationRules.OUTSIDE_OPENING_HOURS);
        assertRejected(NEXT_MONDAY, "19:45", "20:15", ReservationRules.OUTSIDE_OPENING_HOURS);
    }

    @Test
    void endMustBeAfterStart() {
        assertRejected(NEXT_MONDAY, "10:00", "10:00", ReservationRules.END_BEFORE_START);
        assertRejected(NEXT_MONDAY, "11:00", "10:00", ReservationRules.END_BEFORE_START);
    }

    @Test
    void timesMustBeQuarterHours() {
        assertRejected(NEXT_MONDAY, "09:10", "10:00", ReservationRules.NOT_QUARTER_HOUR);
        assertRejected(NEXT_MONDAY, "09:00", "10:20", ReservationRules.NOT_QUARTER_HOUR);
    }

    @Test
    void weekendIsRejected() {
        assertRejected(LocalDate.of(2030, 1, 12), "09:00", "10:00", ReservationRules.WEEKEND);
        assertRejected(LocalDate.of(2030, 1, 13), "09:00", "10:00", ReservationRules.WEEKEND);
    }

    @Test
    void slotThatAlreadyStartedIsRejected() {
        assertRejected(MONDAY, "09:00", "11:00", ReservationRules.IN_THE_PAST);
        assertRejected(MONDAY, "10:00", "11:00", ReservationRules.IN_THE_PAST);
        rules.validate(MONDAY, t("10:15"), t("11:00"));
    }

    @Test
    void bookingIsLimitedToThirtyDaysAhead() {
        rules.validate(MONDAY.plusDays(30), t("09:00"), t("10:00"));
        assertRejected(MONDAY.plusDays(31), "09:00", "10:00", ReservationRules.TOO_FAR);
    }

}
