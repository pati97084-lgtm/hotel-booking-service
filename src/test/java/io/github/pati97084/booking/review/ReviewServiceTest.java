package io.github.pati97084.booking.review;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.pati97084.booking.booking.Booking;
import io.github.pati97084.booking.booking.BookingRepository;
import io.github.pati97084.booking.booking.BookingStatus;
import io.github.pati97084.booking.common.BusinessRuleException;
import io.github.pati97084.booking.common.ConflictException;
import io.github.pati97084.booking.common.NotFoundException;
import io.github.pati97084.booking.guest.Guest;
import io.github.pati97084.booking.hotel.HotelRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2027-06-12T10:00:00Z"), ZoneOffset.UTC);

    @Mock
    private ReviewRepository reviews;
    @Mock
    private BookingRepository bookings;
    @Mock
    private HotelRepository hotels;
    @Mock
    private Booking booking;
    @Mock
    private Guest guest;

    private ReviewService service;

    @BeforeEach
    void setUp() {
        service = new ReviewService(reviews, bookings, hotels, new ReviewProperties(30), CLOCK);
    }

    @Test
    void unknownBookingsAreNotFound() {
        when(bookings.findByReference("BK404")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create("BK404", request("sam@example.com")))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void onlyTheGuestWhoBookedCanReview() {
        bookingBy("sam@example.com");

        assertThatThrownBy(() -> service.create("BK1", request("eve@example.com")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("The e-mail address does not match this booking");
        verify(reviews, never()).save(any());
    }

    @Test
    void reviewWindowIsMeasuredWithTheServiceClock() {
        bookingBy("sam@example.com");
        when(booking.getStatus()).thenReturn(BookingStatus.CHECKED_OUT);
        when(booking.getCheckOut()).thenReturn(LocalDate.of(2027, 5, 1));

        assertThatThrownBy(() -> service.create("BK1", request(" SAM@example.com ")))
                .hasMessage("Reviews must be written within 30 days of check-out");
    }

    @Test
    void aBookingCanOnlyBeReviewedOnce() {
        bookingBy("sam@example.com");
        when(booking.getStatus()).thenReturn(BookingStatus.CHECKED_OUT);
        when(booking.getCheckOut()).thenReturn(LocalDate.of(2027, 6, 10));
        when(booking.getId()).thenReturn(42L);
        when(reviews.existsByBookingId(42L)).thenReturn(true);

        assertThatThrownBy(() -> service.create("BK1", request("sam@example.com")))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Booking BK1 has already been reviewed");
        verify(reviews, never()).save(any());
    }

    @Test
    void summaryOfAnUnknownHotelIsNotFound() {
        when(hotels.existsById(9L)).thenReturn(false);

        assertThatThrownBy(() -> service.summary(9L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void summaryCombinesTheDistributionAndCategoryAverages() {
        when(hotels.existsById(1L)).thenReturn(true);
        when(reviews.ratingDistribution(1L, ReviewStatus.PUBLISHED))
                .thenReturn(List.of(new Object[] {5, 3L}, new Object[] {3, 1L}));
        when(reviews.categoryAverages(1L, ReviewStatus.PUBLISHED))
                .thenReturn(List.<Object[]>of(new Object[] {4.5, null, 4.0}));

        RatingSummary summary = service.summary(1L);

        assertThat(summary.reviewCount()).isEqualTo(4);
        assertThat(summary.averageRating()).isEqualTo(4.5);
        assertThat(summary.distribution()).containsEntry(5, 3L).containsEntry(4, 0L).containsEntry(3, 1L);
        assertThat(summary.averageCleanliness()).isEqualTo(4.5);
        assertThat(summary.averageService()).isNull();
        assertThat(summary.averageLocation()).isEqualTo(4.0);
    }

    private void bookingBy(String email) {
        when(bookings.findByReference("BK1")).thenReturn(Optional.of(booking));
        when(booking.getGuest()).thenReturn(guest);
        when(guest.getEmail()).thenReturn(email);
    }

    private static CreateReviewRequest request(String email) {
        return new CreateReviewRequest(email, 5, null, null, null, "Great stay", null);
    }
}
