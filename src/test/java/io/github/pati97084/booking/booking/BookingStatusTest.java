package io.github.pati97084.booking.booking;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BookingStatusTest {

    @ParameterizedTest
    @CsvSource({
            "PENDING, CONFIRMED, true",
            "PENDING, CANCELLED, true",
            "PENDING, CHECKED_IN, false",
            "CONFIRMED, CHECKED_IN, true",
            "CONFIRMED, CANCELLED, true",
            "CONFIRMED, PENDING, false",
            "CHECKED_IN, CHECKED_OUT, true",
            "CHECKED_IN, CANCELLED, false",
            "CHECKED_OUT, CANCELLED, false",
            "CANCELLED, CONFIRMED, false"
    })
    void enforcesLifecycle(BookingStatus from, BookingStatus to, boolean allowed) {
        assertThat(from.canTransitionTo(to)).isEqualTo(allowed);
    }

    @Test
    void onlyActiveStaysHoldInventory() {
        assertThat(BookingStatus.PENDING.holdsInventory()).isTrue();
        assertThat(BookingStatus.CONFIRMED.holdsInventory()).isTrue();
        assertThat(BookingStatus.CHECKED_IN.holdsInventory()).isTrue();
        assertThat(BookingStatus.CHECKED_OUT.holdsInventory()).isFalse();
        assertThat(BookingStatus.CANCELLED.holdsInventory()).isFalse();
    }
}
