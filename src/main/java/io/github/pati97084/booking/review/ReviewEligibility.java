package io.github.pati97084.booking.review;

import io.github.pati97084.booking.booking.BookingStatus;
import io.github.pati97084.booking.common.BusinessRuleException;
import java.time.LocalDate;

/**
 * Who may review: only guests whose stay is complete, and only for a limited time after
 * the booked check-out date so reviews stay relevant.
 */
public final class ReviewEligibility {

    private ReviewEligibility() {
    }

    public static void check(BookingStatus status, LocalDate checkOut, LocalDate today, int windowDays) {
        if (status != BookingStatus.CHECKED_OUT) {
            throw new BusinessRuleException("Only completed stays can be reviewed");
        }
        if (today.isAfter(checkOut.plusDays(windowDays))) {
            throw new BusinessRuleException("Reviews must be written within " + windowDays
                    + " days of check-out");
        }
    }
}
