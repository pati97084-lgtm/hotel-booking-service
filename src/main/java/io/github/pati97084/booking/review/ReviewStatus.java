package io.github.pati97084.booking.review;

public enum ReviewStatus {
    /** Visible to everyone and counted in the hotel's rating. */
    PUBLISHED,
    /** Removed by a moderator; kept for the record but not shown or counted. */
    HIDDEN
}
