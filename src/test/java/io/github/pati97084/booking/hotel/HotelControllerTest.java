package io.github.pati97084.booking.hotel;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.pati97084.booking.availability.AvailabilityResponse;
import io.github.pati97084.booking.availability.AvailabilityService;
import io.github.pati97084.booking.availability.RoomTypeAvailability;
import io.github.pati97084.booking.common.NotFoundException;
import io.github.pati97084.booking.pricing.PriceQuote;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(HotelController.class)
class HotelControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private HotelService hotelService;

    @MockitoBean
    private AvailabilityService availabilityService;

    @Test
    void createHotelReturnsLocation() throws Exception {
        when(hotelService.createHotel(any())).thenReturn(
                new HotelResponse(7L, "Harbor View", "Seattle", "1 Pier Way", 4, Instant.parse("2027-01-01T00:00:00Z")));

        mockMvc.perform(post("/api/hotels").contentType(MediaType.APPLICATION_JSON).content("""
                        { "name": "Harbor View", "city": "Seattle", "address": "1 Pier Way", "starRating": 4 }
                        """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/hotels/7")))
                .andExpect(jsonPath("$.id").value(7));
    }

    @Test
    void starRatingMustBeBetweenOneAndFive() throws Exception {
        mockMvc.perform(post("/api/hotels").contentType(MediaType.APPLICATION_JSON).content("""
                        { "name": "Harbor View", "city": "Seattle", "address": "1 Pier Way", "starRating": 6 }
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.starRating").exists());
    }

    @Test
    void roomTypeCodeMustBeAlphanumeric() throws Exception {
        mockMvc.perform(post("/api/hotels/7/room-types").contentType(MediaType.APPLICATION_JSON).content("""
                        { "code": "king bed!", "name": "King", "capacity": 2, "totalRooms": 5, "baseRate": 120 }
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.code").value("may only contain letters, digits and dashes"));
    }

    @Test
    void unknownHotelIsNotFound() throws Exception {
        when(hotelService.getHotel(99L)).thenThrow(new NotFoundException("Hotel", 99L));

        mockMvc.perform(get("/api/hotels/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Hotel 99 not found"));
    }

    @Test
    void availabilityRequiresBothDates() throws Exception {
        mockMvc.perform(get("/api/hotels/7/availability").param("checkIn", "2027-01-04"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void availabilityReturnsRoomTypesWithQuotes() throws Exception {
        LocalDate checkIn = LocalDate.of(2027, 1, 4);
        LocalDate checkOut = LocalDate.of(2027, 1, 7);
        PriceQuote quote = new PriceQuote(checkIn, checkOut, 3, List.of(), new BigDecimal("300.00"),
                new BigDecimal("0.00"), new BigDecimal("36.00"), new BigDecimal("336.00"));
        when(availabilityService.search(eq(7L), eq(checkIn), eq(checkOut), eq(2))).thenReturn(
                new AvailabilityResponse(7L, "Harbor View", checkIn, checkOut, 3, 2,
                        List.of(new RoomTypeAvailability(10L, "KING", "Deluxe King", 2, 4, quote))));

        mockMvc.perform(get("/api/hotels/7/availability")
                        .param("checkIn", "2027-01-04").param("checkOut", "2027-01-07").param("guests", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nights").value(3))
                .andExpect(jsonPath("$.roomTypes[0].code").value("KING"))
                .andExpect(jsonPath("$.roomTypes[0].availableRooms").value(4));
    }
}
