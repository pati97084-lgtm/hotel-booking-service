package io.github.pati97084.booking.review;

import java.time.Instant;

/**
 * Public view of a review. The guest is shown as first name and last initial only.
 */
public record ReviewResponse(
        Long id,
        String bookingReference,
        Long hotelId,
        String reviewer,
        int rating,
        Integer cleanliness,
        Integer service,
        Integer location,
        String title,
        String body,
        ReviewStatus status,
        String hotelReply,
        Instant repliedAt,
        Instant createdAt) {

    public static ReviewResponse from(Review review) {
        return new ReviewResponse(
                review.getId(),
                review.getBooking().getReference(),
                review.getHotel().getId(),
                displayName(review.getGuest().getFullName()),
                review.getRating(),
                review.getCleanlinessRating(),
                review.getServiceRating(),
                review.getLocationRating(),
                review.getTitle(),
                review.getBody(),
                review.getStatus(),
                review.getHotelReply(),
                review.getRepliedAt(),
                review.getCreatedAt());
    }

    /** "Sam Carter" becomes "Sam C."; single names are shown as they are. */
    static String displayName(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            return "Guest";
        }
        String[] parts = fullName.strip().split("\\s+");
        if (parts.length == 1) {
            return parts[0];
        }
        return parts[0] + " " + Character.toUpperCase(parts[parts.length - 1].charAt(0)) + ".";
    }
}
