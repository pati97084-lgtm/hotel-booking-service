package io.github.pati97084.booking.config;

import java.math.BigDecimal;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Business settings for pricing and booking rules, bound from the {@code booking.*} properties.
 *
 * @param taxRate tax applied to the discounted subtotal, e.g. 0.12 for 12%
 * @param weekendSurcharge uplift applied to Friday and Saturday nights
 * @param longStayNights minimum stay length that qualifies for the long-stay discount
 * @param longStayDiscount discount applied to the subtotal of long stays
 * @param freeCancellationHours cancellations later than this before arrival are charged one night
 * @param maxStayNights longest stay that can be booked in one reservation
 */
@ConfigurationProperties(prefix = "booking")
public record BookingProperties(
        @DefaultValue("0.12") BigDecimal taxRate,
        @DefaultValue("0.15") BigDecimal weekendSurcharge,
        @DefaultValue("7") int longStayNights,
        @DefaultValue("0.10") BigDecimal longStayDiscount,
        @DefaultValue("48") int freeCancellationHours,
        @DefaultValue("30") int maxStayNights) {
}
