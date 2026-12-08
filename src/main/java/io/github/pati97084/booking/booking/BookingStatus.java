package io.github.pati97084.booking.booking;

import java.util.EnumSet;
import java.util.Set;

/**
 * Lifecycle of a reservation.
 *
 * <pre>
 * PENDING -> CONFIRMED -> CHECKED_IN -> CHECKED_OUT
 *    |           |
 *    +-----------+--> CANCELLED
 * </pre>
 */
public enum BookingStatus {
    PENDING,
    CONFIRMED,
    CHECKED_IN,
    CHECKED_OUT,
    CANCELLED;

    /** Statuses that occupy a room for the nights of the stay. */
    public static final Set<BookingStatus> HOLDING_INVENTORY = EnumSet.of(PENDING, CONFIRMED, CHECKED_IN);

    public boolean canTransitionTo(BookingStatus next) {
        return switch (this) {
            case PENDING -> next == CONFIRMED || next == CANCELLED;
            case CONFIRMED -> next == CHECKED_IN || next == CANCELLED;
            case CHECKED_IN -> next == CHECKED_OUT;
            case CHECKED_OUT, CANCELLED -> false;
        };
    }

    public boolean holdsInventory() {
        return HOLDING_INVENTORY.contains(this);
    }
}
