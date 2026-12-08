package io.github.pati97084.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Runs the whole application against an in-memory database with the real Flyway schema.
 * Each test creates its own hotel so tests stay independent while sharing the context.
 */
@SpringBootTest
@AutoConfigureMockMvc
class BookingFlowIntegrationTest {

    private record Fixture(long hotelId, long roomTypeId) {
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private final LocalDate checkIn = LocalDate.now(ZoneOffset.UTC).plusDays(30);
    private final LocalDate checkOut = checkIn.plusDays(3);

    @Test
    void bookConfirmAndCancelReleasesTheRoom() throws Exception {
        Fixture fixture = createHotelWithRoomType("River Inn", 1);

        availability(fixture.hotelId()).andExpect(jsonPath("$.roomTypes[0].availableRooms").value(1));

        JsonNode booking = postJson("/api/bookings", bookingRequest(fixture.roomTypeId(), "sam@example.com"), 201);
        String reference = booking.get("reference").asText();
        assertThat(booking.get("status").asText()).isEqualTo("PENDING");

        availability(fixture.hotelId()).andExpect(jsonPath("$.roomTypes[0].availableRooms").value(0));
        postJson("/api/bookings", bookingRequest(fixture.roomTypeId(), "other@example.com"), 409);

        JsonNode confirmed = postEmpty("/api/bookings/" + reference + "/confirm", 200);
        assertThat(confirmed.get("status").asText()).isEqualTo("CONFIRMED");

        JsonNode cancelled = postEmpty("/api/bookings/" + reference + "/cancel", 200);
        assertThat(cancelled.get("status").asText()).isEqualTo("CANCELLED");
        assertThat(cancelled.get("cancellationFee").decimalValue()).isEqualByComparingTo("0.00");

        availability(fixture.hotelId()).andExpect(jsonPath("$.roomTypes[0].availableRooms").value(1));

        mockMvc.perform(get("/api/bookings")
                        .param("guestEmail", "SAM@example.com")
                        .param("hotelId", String.valueOf(fixture.hotelId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].reference").value(reference));
    }

    @Test
    void seasonalRateIsUsedInQuotes() throws Exception {
        Fixture fixture = createHotelWithRoomType("Lakeside Lodge", 3);
        postJson("/api/room-types/" + fixture.roomTypeId() + "/seasonal-rates",
                Map.of("name", "Peak season", "startDate", checkIn, "endDate", checkOut, "nightlyRate", 200.00), 201);

        mockMvc.perform(post("/api/bookings/quote")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("roomTypeId", fixture.roomTypeId(), "checkIn", checkIn, "checkOut", checkOut))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nights").value(3))
                .andExpect(jsonPath("$.nightlyRates[0].description", startsWith("Peak season")));
    }

    @Test
    void duplicateRoomTypeCodeIsRejected() throws Exception {
        JsonNode hotel = postJson("/api/hotels",
                Map.of("name", "Hilltop", "city", "Boise", "address", "3 Summit Rd", "starRating", 2), 201);
        String roomTypesUrl = "/api/hotels/" + hotel.get("id").asLong() + "/room-types";
        Map<String, Object> roomType = Map.of("code", "DBL", "name", "Double", "capacity", 2, "totalRooms", 4,
                "baseRate", 90.00);

        postJson(roomTypesUrl, roomType, 201);
        postJson(roomTypesUrl, roomType, 409);
    }

    @Test
    void bookingInThePastIsRejected() throws Exception {
        Fixture fixture = createHotelWithRoomType("Old Town Rooms", 2);
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        Map<String, Object> request = Map.of(
                "roomTypeId", fixture.roomTypeId(),
                "checkIn", today.minusDays(2),
                "checkOut", today.plusDays(1),
                "guests", 1,
                "guest", Map.of("fullName", "Sam Carter", "email", "sam@example.com"));

        postJson("/api/bookings", request, 422);
    }

    @Test
    void healthAndApiDocsAreExposed() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Hotel Booking API"));
    }

    private Fixture createHotelWithRoomType(String hotelName, int totalRooms) throws Exception {
        JsonNode hotel = postJson("/api/hotels",
                Map.of("name", hotelName, "city", "Portland", "address", "12 River St", "starRating", 3), 201);
        long hotelId = hotel.get("id").asLong();
        JsonNode roomType = postJson("/api/hotels/" + hotelId + "/room-types",
                Map.of("code", "std", "name", "Standard Queen", "capacity", 2, "totalRooms", totalRooms,
                        "baseRate", 120.00), 201);
        return new Fixture(hotelId, roomType.get("id").asLong());
    }

    private Map<String, Object> bookingRequest(long roomTypeId, String email) {
        return Map.of(
                "roomTypeId", roomTypeId,
                "checkIn", checkIn,
                "checkOut", checkOut,
                "guests", 2,
                "guest", Map.of("fullName", "Sam Carter", "email", email));
    }

    private ResultActions availability(long hotelId) throws Exception {
        return mockMvc.perform(get("/api/hotels/" + hotelId + "/availability")
                        .param("checkIn", checkIn.toString())
                        .param("checkOut", checkOut.toString()))
                .andExpect(status().isOk());
    }

    private JsonNode postJson(String url, Object body, int expectedStatus) throws Exception {
        MvcResult result = mockMvc.perform(post(url)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().is(expectedStatus))
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private JsonNode postEmpty(String url, int expectedStatus) throws Exception {
        MvcResult result = mockMvc.perform(post(url)).andExpect(status().is(expectedStatus)).andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }
}
