package io.github.pati97084.booking.pricing;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * A nightly rate valid from {@code startDate} to {@code endDate}, both inclusive.
 */
public record RatePeriod(String name, LocalDate startDate, LocalDate endDate, BigDecimal nightlyRate) {

    public RatePeriod {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(startDate, "startDate");
        Objects.requireNonNull(endDate, "endDate");
        Objects.requireNonNull(nightlyRate, "nightlyRate");
        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("endDate must not be before startDate");
        }
    }

    public boolean covers(LocalDate night) {
        return !night.isBefore(startDate) && !night.isAfter(endDate);
    }

    public boolean overlaps(LocalDate from, LocalDate to) {
        return !startDate.isAfter(to) && !endDate.isBefore(from);
    }
}
