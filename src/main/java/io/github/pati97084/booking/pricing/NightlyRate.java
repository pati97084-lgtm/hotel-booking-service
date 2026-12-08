package io.github.pati97084.booking.pricing;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * The price charged for one night of a stay and where it came from.
 */
public record NightlyRate(LocalDate date, BigDecimal rate, String description) {
}
