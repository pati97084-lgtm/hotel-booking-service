package io.github.pati97084.booking.pricing;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Itemised price for a stay.
 *
 * @param subtotal sum of the nightly rates
 * @param discount long-stay discount taken off the subtotal
 * @param tax tax charged on the discounted subtotal
 * @param total amount payable
 */
public record PriceQuote(
        LocalDate checkIn,
        LocalDate checkOut,
        int nights,
        List<NightlyRate> nightlyRates,
        BigDecimal subtotal,
        BigDecimal discount,
        BigDecimal tax,
        BigDecimal total) {

    public PriceQuote {
        nightlyRates = List.copyOf(nightlyRates);
    }
}
