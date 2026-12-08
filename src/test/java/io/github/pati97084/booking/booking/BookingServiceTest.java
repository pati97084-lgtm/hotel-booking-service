package io.github.pati97084.booking.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.pati97084.booking.common.BusinessRuleException;
import io.github.pati97084.booking.common.ConflictException;
import io.github.pati97084.booking.common.NotFoundException;
import io.github.pati97084.booking.config.BookingProperties;
import io.github.pati97084.booking.guest.Guest;
import io.github.pati97084.booking.guest.GuestRepository;
import io.github.pati97084.booking.hotel.Hotel;
import io.github.pati97084.booking.hotel.RoomType;
import io.github.pati97084.booking.hotel.RoomTypeRepository;
import io.github.pati97084.booking.hotel.SeasonalRateRepository;
import io.github.pati97084.booking.pricing.PricingCalculator;
import java.math.BigDecimal;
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
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    private static final Instant NOW = Instant.parse("2027-01-01T09:00:00Z");
    // 2027-01-04 is a Monday, so a three-night stay has no weekend nights
    private static final LocalDate MONDAY = LocalDate.of(2027, 1, 4);

    @Mock
    private BookingRepository bookings;
    @Mock
    private RoomTypeRepository roomTypes;
    @Mock
    private SeasonalRateRepository seasonalRates;
    @Mock
    private GuestRepository guests;
    @Mock
    private BookingReferenceGenerator referenceGenerator;

    private final BookingProperties properties = new BookingProperties(
            new BigDecimal("0.12"), new BigDecimal("0.15"), 7, new BigDecimal("0.10"), 48, 30);

    private BookingService service;
    private RoomType roomType;
    private Guest guest;

    @BeforeEach
    void setUp() {
        service = new BookingService(bookings, roomTypes, seasonalRates, guests, new PricingCalculator(properties),
                referenceGenerator, properties, Clock.fixed(NOW, ZoneOffset.UTC));
        Hotel hotel = new Hotel("Harbor View", "Seattle", "1 Pier Way", 4);
        roomType = new RoomType(hotel, "KING", "Deluxe King", null, 2, 1, new BigDecimal("100.00"));
        ReflectionTestUtils.setField(roomType, "id", 10L);
        guest = new Guest("Ana Lopez", "ana@example.com", null);
    }

    private CreateBookingRequest request(int guestCount) {
        return new CreateBookingRequest(10L, MONDAY, MONDAY.plusDays(3), guestCount,
                new GuestDetails("Ana Lopez", " Ana@Example.com ", "+1 206 555 0100"), "High floor please");
    }

    private Booking existingBooking(LocalDate checkIn, LocalDate checkOut) {
        return new Booking("BKEXISTING", roomType, guest, checkIn, checkOut, 2, new BigDecimal("336.00"), null, NOW);
    }

    @Test
    void createsPendingBookingPricedFromTheQuote() {
        when(roomTypes.findByIdForUpdate(10L)).thenReturn(Optional.of(roomType));
        when(bookings.findOverlapping(eq(10L), any(), any(), any())).thenReturn(List.of());
        when(guests.findByEmail("ana@example.com")).thenReturn(Optional.empty());
        when(guests.save(any(Guest.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(seasonalRates.findOverlapping(eq(10L), any(), any())).thenReturn(List.of());
        when(referenceGenerator.next()).thenReturn("BKABC23456");
        when(bookings.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));

        BookingResponse response = service.create(request(2));

        assertThat(response.reference()).isEqualTo("BKABC23456");
        assertThat(response.status()).isEqualTo(BookingStatus.PENDING);
        assertThat(response.nights()).isEqualTo(3);
        assertThat(response.totalPrice()).isEqualByComparingTo("336.00");
        assertThat(response.guest().email()).isEqualTo("ana@example.com");
        assertThat(response.specialRequests()).isEqualTo("High floor please");
    }

    @Test
    void returningGuestIsReusedAndUpdated() {
        when(roomTypes.findByIdForUpdate(10L)).thenReturn(Optional.of(roomType));
        when(bookings.findOverlapping(eq(10L), any(), any(), any())).thenReturn(List.of());
        when(guests.findByEmail("ana@example.com")).thenReturn(Optional.of(guest));
        when(seasonalRates.findOverlapping(eq(10L), any(), any())).thenReturn(List.of());
        when(referenceGenerator.next()).thenReturn("BKABC23456");
        when(bookings.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.create(request(1));

        verify(guests, never()).save(any());
        assertThat(guest.getPhone()).isEqualTo("+1 206 555 0100");
    }

    @Test
    void refusesWhenEveryRoomIsTaken() {
        when(roomTypes.findByIdForUpdate(10L)).thenReturn(Optional.of(roomType));
        when(bookings.findOverlapping(eq(10L), any(), any(), any()))
                .thenReturn(List.of(existingBooking(MONDAY.plusDays(1), MONDAY.plusDays(2))));

        assertThatThrownBy(() -> service.create(request(2)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("No Deluxe King rooms available");
    }

    @Test
    void refusesMoreGuestsThanTheRoomSleeps() {
        when(roomTypes.findByIdForUpdate(10L)).thenReturn(Optional.of(roomType));

        assertThatThrownBy(() -> service.create(request(3)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("at most 2 guests");
    }

    @Test
    void refusesInactiveRoomTypes() {
        roomType.deactivate();
        when(roomTypes.findByIdForUpdate(10L)).thenReturn(Optional.of(roomType));

        assertThatThrownBy(() -> service.create(request(2)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("no longer bookable");
    }

    @Test
    void cancellingWellBeforeArrivalIsFree() {
        Booking booking = existingBooking(MONDAY.plusDays(6), MONDAY.plusDays(9));
        booking.transitionTo(BookingStatus.CONFIRMED, NOW);
        when(bookings.findByReference("BKEXISTING")).thenReturn(Optional.of(booking));

        BookingResponse response = service.cancel("BKEXISTING");

        assertThat(response.status()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(response.cancellationFee()).isEqualByComparingTo("0.00");
    }

    @Test
    void lateCancellationIsChargedOneNight() {
        // arrival 2027-01-02 15:00 UTC is 30 hours after NOW, inside the 48 hour window
        Booking booking = existingBooking(LocalDate.of(2027, 1, 2), LocalDate.of(2027, 1, 5));
        booking.transitionTo(BookingStatus.CONFIRMED, NOW);
        when(bookings.findByReference("BKEXISTING")).thenReturn(Optional.of(booking));

        BookingResponse response = service.cancel("BKEXISTING");

        assertThat(response.cancellationFee()).isEqualByComparingTo("112.00");
    }

    @Test
    void unconfirmedBookingsCancelForFree() {
        Booking booking = existingBooking(LocalDate.of(2027, 1, 2), LocalDate.of(2027, 1, 5));
        when(bookings.findByReference("BKEXISTING")).thenReturn(Optional.of(booking));

        assertThat(service.cancel("BKEXISTING").cancellationFee()).isEqualByComparingTo("0.00");
    }

    @Test
    void checkInIsNotAllowedBeforeArrivalDate() {
        Booking booking = existingBooking(MONDAY, MONDAY.plusDays(3));
        booking.transitionTo(BookingStatus.CONFIRMED, NOW);
        when(bookings.findByReference("BKEXISTING")).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> service.checkIn("BKEXISTING"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("opens on 2027-01-04");
    }

    @Test
    void pendingBookingCannotBeCheckedOut() {
        Booking booking = existingBooking(MONDAY, MONDAY.plusDays(3));
        when(bookings.findByReference("BKEXISTING")).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> service.checkOut("BKEXISTING"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("cannot move from PENDING to CHECKED_OUT");
    }

    @Test
    void unknownReferenceIsNotFound() {
        when(bookings.findByReference("BKMISSING")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get("BKMISSING")).isInstanceOf(NotFoundException.class);
    }

    @Test
    void quoteRejectsPastDates() {
        when(roomTypes.findById(10L)).thenReturn(Optional.of(roomType));

        assertThatThrownBy(() -> service.quote(new QuoteRequest(10L, LocalDate.of(2026, 12, 30),
                LocalDate.of(2027, 1, 2))))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("past");
    }
}
