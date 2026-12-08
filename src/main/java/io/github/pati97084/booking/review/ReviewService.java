package io.github.pati97084.booking.review;

import io.github.pati97084.booking.booking.Booking;
import io.github.pati97084.booking.booking.BookingRepository;
import io.github.pati97084.booking.common.BusinessRuleException;
import io.github.pati97084.booking.common.ConflictException;
import io.github.pati97084.booking.common.NotFoundException;
import io.github.pati97084.booking.common.PageResponse;
import io.github.pati97084.booking.hotel.HotelRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ReviewService {

    static final int MAX_PAGE_SIZE = 50;

    private final ReviewRepository reviews;
    private final BookingRepository bookings;
    private final HotelRepository hotels;
    private final ReviewProperties properties;
    private final Clock clock;

    public ReviewService(ReviewRepository reviews, BookingRepository bookings, HotelRepository hotels,
                         ReviewProperties properties, Clock clock) {
        this.reviews = reviews;
        this.bookings = bookings;
        this.hotels = hotels;
        this.properties = properties;
        this.clock = clock;
    }

    public ReviewResponse create(String bookingReference, CreateReviewRequest request) {
        Booking booking = bookings.findByReference(bookingReference)
                .orElseThrow(() -> new NotFoundException("Booking", bookingReference));
        if (!booking.getGuest().getEmail().equalsIgnoreCase(request.guestEmail().strip())) {
            throw new BusinessRuleException("The e-mail address does not match this booking");
        }
        ReviewEligibility.check(booking.getStatus(), booking.getCheckOut(), LocalDate.now(clock),
                properties.windowDays());
        if (reviews.existsByBookingId(booking.getId())) {
            throw new ConflictException("Booking " + bookingReference + " has already been reviewed");
        }

        Review review = new Review(booking, request.rating(), request.cleanliness(), request.service(),
                request.location(), request.title().strip(), blankToNull(request.body()), clock.instant());
        return ReviewResponse.from(reviews.save(review));
    }

    @Transactional(readOnly = true)
    public ReviewResponse getForBooking(String bookingReference) {
        return reviews.findByBookingReference(bookingReference)
                .map(ReviewResponse::from)
                .orElseThrow(() -> new NotFoundException("Review for booking", bookingReference));
    }

    @Transactional(readOnly = true)
    public PageResponse<ReviewResponse> listForHotel(Long hotelId, int minRating, ReviewSort sort, int page,
                                                     int size) {
        requireHotel(hotelId);
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_PAGE_SIZE), sort.sort());
        return PageResponse.from(reviews.findByHotelIdAndStatusAndRatingGreaterThanEqual(
                hotelId, ReviewStatus.PUBLISHED, Math.clamp(minRating, 1, 5), pageable), ReviewResponse::from);
    }

    @Transactional(readOnly = true)
    public RatingSummary summary(Long hotelId) {
        requireHotel(hotelId);
        Map<Integer, Long> counts = new HashMap<>();
        for (Object[] row : reviews.ratingDistribution(hotelId, ReviewStatus.PUBLISHED)) {
            counts.put(((Number) row[0]).intValue(), ((Number) row[1]).longValue());
        }
        List<Object[]> averages = reviews.categoryAverages(hotelId, ReviewStatus.PUBLISHED);
        Object[] row = averages.isEmpty() ? new Object[3] : averages.get(0);
        return RatingSummary.of(hotelId, counts, toDouble(row[0]), toDouble(row[1]), toDouble(row[2]));
    }

    public ReviewResponse reply(Long reviewId, ReplyRequest request) {
        Review review = require(reviewId);
        review.reply(request.text().strip(), clock.instant());
        return ReviewResponse.from(review);
    }

    public ReviewResponse hide(Long reviewId, ModerationRequest request) {
        Review review = require(reviewId);
        review.hide(request.reason().strip(), clock.instant());
        return ReviewResponse.from(review);
    }

    public ReviewResponse publish(Long reviewId) {
        Review review = require(reviewId);
        review.publish(clock.instant());
        return ReviewResponse.from(review);
    }

    private Review require(Long reviewId) {
        return reviews.findById(reviewId).orElseThrow(() -> new NotFoundException("Review", reviewId));
    }

    private void requireHotel(Long hotelId) {
        if (!hotels.existsById(hotelId)) {
            throw new NotFoundException("Hotel", hotelId);
        }
    }

    private static Double toDouble(Object value) {
        return value == null ? null : ((Number) value).doubleValue();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
