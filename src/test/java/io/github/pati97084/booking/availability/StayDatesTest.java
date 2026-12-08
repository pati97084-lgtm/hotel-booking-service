package io.github.pati97084.booking.availability;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.pati97084.booking.common.BusinessRuleException;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class StayDatesTest {

    private static final LocalDate TODAY = LocalDate.of(2027, 5, 10);

    @Test
    void acceptsValidStay() {
        assertThatCode(() -> StayDates.validate(TODAY, TODAY.plusDays(2), TODAY, 30)).doesNotThrowAnyException();
    }

    @Test
    void rejectsCheckoutOnOrBeforeCheckin() {
        assertThatThrownBy(() -> StayDates.validate(TODAY.plusDays(2), TODAY.plusDays(2), TODAY, 30))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("after checkIn");
    }

    @Test
    void rejectsPastArrival() {
        assertThatThrownBy(() -> StayDates.validate(TODAY.minusDays(1), TODAY.plusDays(1), TODAY, 30))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("past");
    }

    @Test
    void rejectsStaysLongerThanTheMaximum() {
        assertThatThrownBy(() -> StayDates.validate(TODAY, TODAY.plusDays(31), TODAY, 30))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("30 nights");
    }
}
