package io.github.pati97084.booking.pricing;

import io.github.pati97084.booking.config.BookingProperties;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Prices a stay night by night.
 *
 * <ol>
 *   <li>Each night uses the most specific seasonal rate covering it (the one that
 *       started most recently), falling back to the room type's base rate.</li>
 *   <li>Friday and Saturday nights get the weekend surcharge.</li>
 *   <li>Stays of at least {@code longStayNights} get the long-stay discount.</li>
 *   <li>Tax is charged on the discounted subtotal.</li>
 * </ol>
 * All amounts are rounded half-up to cents.
 */
@Component
public class PricingCalculator {

    private static final int MONEY_SCALE = 2;
    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(MONEY_SCALE);

    private final BookingProperties properties;

    public PricingCalculator(BookingProperties properties) {
        this.properties = properties;
    }

    public PriceQuote quote(BigDecimal baseRate, List<RatePeriod> seasonalRates,
                            LocalDate checkIn, LocalDate checkOut) {
        if (!checkOut.isAfter(checkIn)) {
            throw new IllegalArgumentException("checkOut must be after checkIn");
        }

        List<NightlyRate> nightlyRates = new ArrayList<>();
        for (LocalDate night = checkIn; night.isBefore(checkOut); night = night.plusDays(1)) {
            nightlyRates.add(rateFor(night, baseRate, seasonalRates));
        }

        BigDecimal subtotal = money(nightlyRates.stream()
                .map(NightlyRate::rate)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        BigDecimal discount = nightlyRates.size() >= properties.longStayNights()
                ? money(subtotal.multiply(properties.longStayDiscount()))
                : ZERO;
        BigDecimal taxable = subtotal.subtract(discount);
        BigDecimal tax = money(taxable.multiply(properties.taxRate()));

        return new PriceQuote(checkIn, checkOut, nightlyRates.size(), nightlyRates,
                subtotal, discount, tax, taxable.add(tax));
    }

    NightlyRate rateFor(LocalDate night, BigDecimal baseRate, List<RatePeriod> seasonalRates) {
        Optional<RatePeriod> season = seasonalRates.stream()
                .filter(period -> period.covers(night))
                .max(Comparator.comparing(RatePeriod::startDate));

        BigDecimal rate = season.map(RatePeriod::nightlyRate).orElse(baseRate);
        String description = season.map(RatePeriod::name).orElse("Base rate");

        if (isWeekendNight(night)) {
            rate = rate.multiply(BigDecimal.ONE.add(properties.weekendSurcharge()));
            description = description + " + weekend";
        }
        return new NightlyRate(night, money(rate), description);
    }

    static boolean isWeekendNight(LocalDate night) {
        DayOfWeek day = night.getDayOfWeek();
        return day == DayOfWeek.FRIDAY || day == DayOfWeek.SATURDAY;
    }

    private static BigDecimal money(BigDecimal amount) {
        return amount.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }
}
