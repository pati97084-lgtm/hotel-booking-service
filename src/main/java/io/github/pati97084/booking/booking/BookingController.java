package io.github.pati97084.booking.booking;

import io.github.pati97084.booking.common.PageResponse;
import io.github.pati97084.booking.pricing.PriceQuote;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.LocalDate;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/bookings")
@Tag(name = "Bookings", description = "Quotes, reservations and the booking lifecycle")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping("/quote")
    @Operation(summary = "Price a stay without booking it")
    public PriceQuote quote(@Valid @RequestBody QuoteRequest request) {
        return bookingService.quote(request);
    }

    @PostMapping
    @Operation(summary = "Book a room")
    public ResponseEntity<BookingResponse> create(@Valid @RequestBody CreateBookingRequest request) {
        BookingResponse booking = bookingService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{reference}")
                .buildAndExpand(booking.reference())
                .toUri();
        return ResponseEntity.created(location).body(booking);
    }

    @GetMapping("/{reference}")
    @Operation(summary = "Get a booking by reference")
    public BookingResponse get(@PathVariable String reference) {
        return bookingService.get(reference);
    }

    @GetMapping
    @Operation(summary = "Search bookings")
    public PageResponse<BookingResponse> search(
            @RequestParam(required = false) Long hotelId,
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(required = false) String guestEmail,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate arrivalFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate arrivalTo,
            @PageableDefault(size = 20, sort = "checkIn") Pageable pageable) {
        BookingSearchCriteria criteria = new BookingSearchCriteria(hotelId, status, guestEmail, arrivalFrom, arrivalTo);
        return bookingService.search(criteria, pageable);
    }

    @PostMapping("/{reference}/confirm")
    @Operation(summary = "Confirm a pending booking")
    public BookingResponse confirm(@PathVariable String reference) {
        return bookingService.confirm(reference);
    }

    @PostMapping("/{reference}/cancel")
    @Operation(summary = "Cancel a booking, applying the cancellation policy")
    public BookingResponse cancel(@PathVariable String reference) {
        return bookingService.cancel(reference);
    }

    @PostMapping("/{reference}/check-in")
    @Operation(summary = "Check the guest in")
    public BookingResponse checkIn(@PathVariable String reference) {
        return bookingService.checkIn(reference);
    }

    @PostMapping("/{reference}/check-out")
    @Operation(summary = "Check the guest out")
    public BookingResponse checkOut(@PathVariable String reference) {
        return bookingService.checkOut(reference);
    }
}
