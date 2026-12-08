package io.github.pati97084.booking.booking;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.pati97084.booking.common.BusinessRuleException;
import io.github.pati97084.booking.common.ConflictException;
import io.github.pati97084.booking.common.NotFoundException;
import io.github.pati97084.booking.common.PageResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(BookingController.class)
class BookingControllerTest {

    private static final String VALID_BOOKING = """
            {
              "roomTypeId": 10,
              "checkIn": "2027-01-04",
              "checkOut": "2027-01-07",
              "guests": 2,
              "guest": { "fullName": "Ana Lopez", "email": "ana@example.com" }
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BookingService bookingService;

    private static BookingResponse booking(BookingStatus status) {
        Instant created = Instant.parse("2027-01-01T09:00:00Z");
        return new BookingResponse("BKABC23456", status, 1L, "Harbor View", 10L, "Deluxe King",
                new GuestResponse(5L, "Ana Lopez", "ana@example.com", null),
                LocalDate.of(2027, 1, 4), LocalDate.of(2027, 1, 7), 3, 2,
                new BigDecimal("336.00"), null, null, created, created);
    }

    @Test
    void createReturnsCreatedWithLocation() throws Exception {
        when(bookingService.create(any())).thenReturn(booking(BookingStatus.PENDING));

        mockMvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content(VALID_BOOKING))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/bookings/BKABC23456")))
                .andExpect(jsonPath("$.reference").value("BKABC23456"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.checkIn").value("2027-01-04"))
                .andExpect(jsonPath("$.guest.email").value("ana@example.com"));
    }

    @Test
    void invalidBookingListsFieldErrors() throws Exception {
        String invalid = """
                { "roomTypeId": 10, "checkIn": "2027-01-04", "checkOut": "2027-01-07", "guests": 0,
                  "guest": { "fullName": "Ana Lopez", "email": "not-an-email" } }
                """;

        mockMvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content(invalid))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.errors.guests").exists())
                .andExpect(jsonPath("$.errors['guest.email']").exists());
    }

    @Test
    void malformedJsonIsBadRequest() throws Exception {
        mockMvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content("{ not json"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void fullyBookedIsConflict() throws Exception {
        when(bookingService.create(any())).thenThrow(new ConflictException("No Deluxe King rooms available"));

        mockMvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content(VALID_BOOKING))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("No Deluxe King rooms available"));
    }

    @Test
    void unknownBookingIsNotFound() throws Exception {
        when(bookingService.get("BKMISSING")).thenThrow(new NotFoundException("Booking", "BKMISSING"));

        mockMvc.perform(get("/api/bookings/BKMISSING"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Booking BKMISSING not found"));
    }

    @Test
    void invalidTransitionIsUnprocessable() throws Exception {
        when(bookingService.checkOut("BKABC23456"))
                .thenThrow(new BusinessRuleException("Booking BKABC23456 cannot move from PENDING to CHECKED_OUT"));

        mockMvc.perform(post("/api/bookings/BKABC23456/check-out"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.title").value("Business rule violated"));
    }

    @Test
    void cancelReturnsUpdatedBooking() throws Exception {
        when(bookingService.cancel("BKABC23456")).thenReturn(booking(BookingStatus.CANCELLED));

        mockMvc.perform(post("/api/bookings/BKABC23456/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void searchPassesFiltersToService() throws Exception {
        when(bookingService.search(any(), any(Pageable.class)))
                .thenReturn(new PageResponse<>(List.of(booking(BookingStatus.CONFIRMED)), 0, 20, 1, 1));

        mockMvc.perform(get("/api/bookings").param("hotelId", "1").param("status", "CONFIRMED")
                        .param("arrivalFrom", "2027-01-01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].reference").value("BKABC23456"));

        verify(bookingService).search(
                eq(new BookingSearchCriteria(1L, BookingStatus.CONFIRMED, null, LocalDate.of(2027, 1, 1), null)),
                any(Pageable.class));
    }

    @Test
    void unknownStatusFilterIsBadRequest() throws Exception {
        mockMvc.perform(get("/api/bookings").param("status", "LOST"))
                .andExpect(status().isBadRequest());
    }
}
