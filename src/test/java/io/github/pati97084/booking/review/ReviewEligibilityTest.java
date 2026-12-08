package io.github.pati97084.booking.review;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.pati97084.booking.booking.BookingStatus;
import io.github.pati97084.booking.common.BusinessRuleException;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class ReviewEligibilityTest {

    private static final LocalDate CHECK_OUT = LocalDate.of(2027, 6, 10);

    @Test
    void completedStaysCanBeReviewedUntilTheWindowCloses() {
        assertThatCode(() -> ReviewEligibility.check(BookingStatus.CHECKED_OUT, CHECK_OUT, CHECK_OUT, 30))
                .doesNotThrowAnyException();
        assertThatCode(() -> ReviewEligibility.check(BookingStatus.CHECKED_OUT, CHECK_OUT,
                CHECK_OUT.plusDays(30), 30))
                .doesNotThrowAnyException();
    }

    @Test
    void earlyCheckOutCanBeReviewedStraightAway() {
        assertThatCode(() -> ReviewEligibility.check(BookingStatus.CHECKED_OUT, CHECK_OUT,
                CHECK_OUT.minusDays(2), 30))
                .doesNotThrowAnyException();
    }

    @Test
    void lateReviewsAreRejected() {
        assertThatThrownBy(() -> ReviewEligibility.check(BookingStatus.CHECKED_OUT, CHECK_OUT,
                CHECK_OUT.plusDays(31), 30))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Reviews must be written within 30 days of check-out");
    }

    @ParameterizedTest
    @EnumSource(value = BookingStatus.class, names = "CHECKED_OUT", mode = EnumSource.Mode.EXCLUDE)
    void onlyCompletedStaysQualify(BookingStatus status) {
        assertThatThrownBy(() -> ReviewEligibility.check(status, CHECK_OUT, CHECK_OUT, 30))
                .hasMessage("Only completed stays can be reviewed");
    }
}
