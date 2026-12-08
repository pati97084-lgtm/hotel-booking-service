package io.github.pati97084.booking.availability;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class OccupancyCalculatorTest {

    private static final LocalDate DAY_1 = LocalDate.of(2027, 3, 1);

    private static StayPeriod stay(int fromDay, int toDay) {
        return new StayPeriod(DAY_1.plusDays(fromDay - 1L), DAY_1.plusDays(toDay - 1L));
    }

    @Test
    void countsRoomsTakenEachNight() {
        List<StayPeriod> stays = List.of(stay(1, 3), stay(2, 4), stay(2, 3));

        Map<LocalDate, Integer> occupancy = OccupancyCalculator.nightlyOccupancy(stays, DAY_1, DAY_1.plusDays(4));

        assertThat(occupancy).containsExactly(
                Map.entry(DAY_1, 1),
                Map.entry(DAY_1.plusDays(1), 3),
                Map.entry(DAY_1.plusDays(2), 1),
                Map.entry(DAY_1.plusDays(3), 0));
    }

    @Test
    void checkoutDayIsFreeForTheNextGuest() {
        List<StayPeriod> stays = List.of(stay(1, 3));

        assertThat(OccupancyCalculator.peakOccupancy(stays, DAY_1.plusDays(2), DAY_1.plusDays(4))).isZero();
    }

    @Test
    void peakIsHighestSingleNight() {
        List<StayPeriod> stays = List.of(stay(1, 2), stay(3, 4), stay(3, 5));

        assertThat(OccupancyCalculator.peakOccupancy(stays, DAY_1, DAY_1.plusDays(5))).isEqualTo(2);
    }

    @Test
    void noStaysMeansNoOccupancy() {
        assertThat(OccupancyCalculator.peakOccupancy(List.of(), DAY_1, DAY_1.plusDays(3))).isZero();
    }
}
