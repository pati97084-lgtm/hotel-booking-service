package io.github.pati97084.booking.pricing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.pati97084.booking.config.BookingProperties;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class PricingCalculatorTest {

    // 2027-01-04 is a Monday
    private static final LocalDate MONDAY = LocalDate.of(2027, 1, 4);
    private static final BigDecimal BASE_RATE = new BigDecimal("100.00");

    private final PricingCalculator calculator = new PricingCalculator(new BookingProperties(
            new BigDecimal("0.12"), new BigDecimal("0.15"), 7, new BigDecimal("0.10"), 48, 30));

    @Test
    void weekdayStayUsesBaseRatePlusTax() {
        PriceQuote quote = calculator.quote(BASE_RATE, List.of(), MONDAY, MONDAY.plusDays(3));

        assertThat(quote.nights()).isEqualTo(3);
        assertThat(quote.subtotal()).isEqualByComparingTo("300.00");
        assertThat(quote.discount()).isEqualByComparingTo("0.00");
        assertThat(quote.tax()).isEqualByComparingTo("36.00");
        assertThat(quote.total()).isEqualByComparingTo("336.00");
    }

    @Test
    void fridayAndSaturdayNightsGetWeekendSurcharge() {
        LocalDate thursday = MONDAY.plusDays(3);

        PriceQuote quote = calculator.quote(BASE_RATE, List.of(), thursday, thursday.plusDays(3));

        assertThat(quote.nightlyRates()).extracting(NightlyRate::rate)
                .usingComparatorForType(BigDecimal::compareTo, BigDecimal.class)
                .containsExactly(new BigDecimal("100.00"), new BigDecimal("115.00"), new BigDecimal("115.00"));
        assertThat(quote.nightlyRates().get(1).description()).isEqualTo("Base rate + weekend");
        assertThat(quote.subtotal()).isEqualByComparingTo("330.00");
        assertThat(quote.total()).isEqualByComparingTo("369.60");
    }

    @Test
    void longStaysAreDiscountedBeforeTax() {
        PriceQuote quote = calculator.quote(BASE_RATE, List.of(), MONDAY, MONDAY.plusDays(7));

        assertThat(quote.subtotal()).isEqualByComparingTo("730.00");
        assertThat(quote.discount()).isEqualByComparingTo("73.00");
        assertThat(quote.tax()).isEqualByComparingTo("78.84");
        assertThat(quote.total()).isEqualByComparingTo("735.84");
    }

    @Test
    void seasonalRateReplacesBaseRateOnCoveredNights() {
        RatePeriod festival = new RatePeriod("Winter Festival", MONDAY.plusDays(1), MONDAY.plusDays(2),
                new BigDecimal("180.00"));

        PriceQuote quote = calculator.quote(BASE_RATE, List.of(festival), MONDAY, MONDAY.plusDays(3));

        assertThat(quote.subtotal()).isEqualByComparingTo("460.00");
        assertThat(quote.nightlyRates().get(1).description()).isEqualTo("Winter Festival");
    }

    @Test
    void mostRecentlyStartedSeasonWinsWhenPeriodsOverlap() {
        RatePeriod january = new RatePeriod("January", LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 31),
                new BigDecimal("150.00"));
        RatePeriod conference = new RatePeriod("Conference", MONDAY.plusDays(1), MONDAY.plusDays(1),
                new BigDecimal("200.00"));

        PriceQuote quote = calculator.quote(BASE_RATE, List.of(january, conference), MONDAY, MONDAY.plusDays(2));

        assertThat(quote.nightlyRates().get(0).rate()).isEqualByComparingTo("150.00");
        assertThat(quote.nightlyRates().get(1).rate()).isEqualByComparingTo("200.00");
    }

    @Test
    void rejectsEmptyStay() {
        assertThatThrownBy(() -> calculator.quote(BASE_RATE, List.of(), MONDAY, MONDAY))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void detectsWeekendNights() {
        assertThat(PricingCalculator.isWeekendNight(MONDAY.plusDays(4))).isTrue();
        assertThat(PricingCalculator.isWeekendNight(MONDAY.plusDays(5))).isTrue();
        assertThat(PricingCalculator.isWeekendNight(MONDAY.plusDays(6))).isFalse();
    }
}
