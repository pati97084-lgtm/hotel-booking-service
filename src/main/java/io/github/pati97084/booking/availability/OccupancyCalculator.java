package io.github.pati97084.booking.availability;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Map;
import java.util.TreeMap;

/**
 * Counts how many rooms are taken on each night of a date range.
 */
public final class OccupancyCalculator {

    private OccupancyCalculator() {
    }

    /** Rooms occupied per night in {@code [from, to)}, in date order. */
    public static Map<LocalDate, Integer> nightlyOccupancy(Collection<StayPeriod> stays,
                                                           LocalDate from, LocalDate to) {
        Map<LocalDate, Integer> occupancy = new TreeMap<>();
        for (LocalDate night = from; night.isBefore(to); night = night.plusDays(1)) {
            LocalDate current = night;
            int taken = (int) stays.stream().filter(stay -> stay.coversNight(current)).count();
            occupancy.put(night, taken);
        }
        return occupancy;
    }

    /**
     * Highest number of rooms occupied on any single night in {@code [from, to)}. A new
     * stay over that range fits only if this is below the number of rooms available.
     */
    public static int peakOccupancy(Collection<StayPeriod> stays, LocalDate from, LocalDate to) {
        return nightlyOccupancy(stays, from, to).values().stream()
                .mapToInt(Integer::intValue)
                .max()
                .orElse(0);
    }
}
