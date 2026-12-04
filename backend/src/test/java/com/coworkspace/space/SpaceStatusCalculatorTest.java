package com.coworkspace.space;

import static org.assertj.core.api.Assertions.assertThat;

import com.coworkspace.space.SpaceStatusCalculator.Result;
import com.coworkspace.space.SpaceStatusCalculator.Slot;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class SpaceStatusCalculatorTest {

    private static final Instant NOW = Instant.parse("2030-01-07T10:00:00Z");

    private static Slot slot(String start, String end) {
        return new Slot(Instant.parse("2030-01-07T" + start + ":00Z"), Instant.parse("2030-01-07T" + end + ":00Z"));
    }

    @Test
    void inactiveSpaceIsInactiveEvenWhenReserved() {
        Result result = SpaceStatusCalculator.compute(false, List.of(slot("09:00", "11:00")), NOW);

        assertThat(result.status()).isEqualTo(SpaceStatus.INACTIVE);
    }

    @Test
    void reservationEndingExactlyNowLeavesTheSpaceFree() {
        Result result = SpaceStatusCalculator.compute(true, List.of(slot("09:00", "10:00")), NOW);

        assertThat(result).isEqualTo(new Result(SpaceStatus.FREE, null));
    }

    @Test
    void currentReservationWinsOverALaterOne() {
        Result result = SpaceStatusCalculator.compute(true,
                List.of(slot("14:00", "15:00"), slot("10:00", "11:30")), NOW);

        assertThat(result).isEqualTo(new Result(SpaceStatus.OCCUPIED, Instant.parse("2030-01-07T11:30:00Z")));
    }

    @Test
    void nextReservationOfTheDayIsAnnounced() {
        Result result = SpaceStatusCalculator.compute(true,
                List.of(slot("16:00", "17:00"), slot("13:00", "14:00")), NOW);

        assertThat(result).isEqualTo(
                new Result(SpaceStatus.RESERVED_LATER_TODAY, Instant.parse("2030-01-07T13:00:00Z")));
    }
}
