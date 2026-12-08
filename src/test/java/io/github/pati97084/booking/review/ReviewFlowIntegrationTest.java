package io.github.pati97084.booking.review;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Reviews against the full application. Stays start today so they can be checked in and
 * out without moving the clock.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ReviewFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private final LocalDate today = LocalDate.now(ZoneOffset.UTC);

    @Test
    void guestsReviewCompletedStaysAndHotelsSeeTheSummary() throws Exception {
        long hotelId = createHotel("Seaside Rooms");
        long roomTypeId = createRoomType(hotelId, 3);

        String first = completedStay(roomTypeId, "Sam Carter", "sam@example.com");
        String second = completedStay(roomTypeId, "Ana Lopez", "ana@example.com");
        String upcoming = booking(roomTypeId, "Lee Park", "lee@example.com");

        review(first, "someone@else.com", 4)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value("The e-mail address does not match this booking"));
        review(upcoming, "lee@example.com", 5)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value("Only completed stays can be reviewed"));

        JsonNode created = read(review(first, "SAM@example.com", 4)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reviewer").value("Sam C."))
                .andExpect(jsonPath("$.status").value("PUBLISHED")));
        review(first, "sam@example.com", 5).andExpect(status().isConflict());
        review(second, "ana@example.com", 2).andExpect(status().isCreated());

        mockMvc.perform(get("/api/hotels/{id}/rating-summary", hotelId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reviewCount").value(2))
                .andExpect(jsonPath("$.averageRating").value(3.0))
                .andExpect(jsonPath("$.distribution['4']").value(1))
                .andExpect(jsonPath("$.distribution['2']").value(1))
                .andExpect(jsonPath("$.averageCleanliness").value(4.0));

        mockMvc.perform(get("/api/hotels/{id}/reviews", hotelId).param("sort", "LOWEST"))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].rating").value(2));
        mockMvc.perform(get("/api/hotels/{id}/reviews", hotelId).param("minRating", "3"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].bookingReference").value(first));

        long reviewId = created.get("id").asLong();
        mockMvc.perform(put("/api/reviews/{id}/reply", reviewId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"Thank you, Sam!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hotelReply").value("Thank you, Sam!"));
        mockMvc.perform(get("/api/bookings/{ref}/review", first))
                .andExpect(jsonPath("$.hotelReply").value("Thank you, Sam!"));

        mockMvc.perform(post("/api/reviews/{id}/hide", reviewId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\": \"Contains personal data\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("HIDDEN"));
        mockMvc.perform(get("/api/hotels/{id}/rating-summary", hotelId))
                .andExpect(jsonPath("$.reviewCount").value(1))
                .andExpect(jsonPath("$.averageRating").value(2.0));

        mockMvc.perform(post("/api/reviews/{id}/publish", reviewId)).andExpect(status().isOk());
        mockMvc.perform(get("/api/hotels/{id}/reviews", hotelId))
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void unknownHotelsAndBookingsAreNotFound() throws Exception {
        mockMvc.perform(get("/api/hotels/{id}/rating-summary", 999_999)).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/bookings/{ref}/review", "BKNOPE0000")).andExpect(status().isNotFound());
        review("BKNOPE0000", "x@example.com", 3).andExpect(status().isNotFound());
    }

    @Test
    void ratingsOutsideOneToFiveAreInvalid() throws Exception {
        mockMvc.perform(post("/api/bookings/{ref}/review", "BKANY00000")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"guestEmail\": \"x@example.com\", \"rating\": 6, \"title\": \"Too good\"}"))
                .andExpect(status().isBadRequest());
    }

    private String completedStay(long roomTypeId, String name, String email) throws Exception {
        String reference = booking(roomTypeId, name, email);
        for (String action : new String[] {"confirm", "check-in", "check-out"}) {
            mockMvc.perform(post("/api/bookings/{ref}/" + action, reference)).andExpect(status().isOk());
        }
        return reference;
    }

    private String booking(long roomTypeId, String name, String email) throws Exception {
        Map<String, Object> request = Map.of(
                "roomTypeId", roomTypeId,
                "checkIn", today,
                "checkOut", today.plusDays(2),
                "guests", 1,
                "guest", Map.of("fullName", name, "email", email));
        return read(postJson("/api/bookings", request).andExpect(status().isCreated())).get("reference").asText();
    }

    private ResultActions review(String reference, String email, int rating) throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("guestEmail", email);
        request.put("rating", rating);
        request.put("cleanliness", 4);
        request.put("title", rating >= 4 ? "Lovely stay" : "Not great");
        request.put("body", "Room was as described.");
        return postJson("/api/bookings/" + reference + "/review", request);
    }

    private long createHotel(String name) throws Exception {
        Map<String, Object> request = Map.of("name", name, "city", "Porto", "address", "9 Rua Nova", "starRating", 3);
        return read(postJson("/api/hotels", request).andExpect(status().isCreated())).get("id").asLong();
    }

    private long createRoomType(long hotelId, int rooms) throws Exception {
        Map<String, Object> request = Map.of("code", "STD", "name", "Standard", "capacity", 2,
                "totalRooms", rooms, "baseRate", 95.00);
        return read(postJson("/api/hotels/" + hotelId + "/room-types", request)
                .andExpect(status().isCreated())).get("id").asLong();
    }

    private ResultActions postJson(String url, Object body) throws Exception {
        return mockMvc.perform(post(url)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)));
    }

    private JsonNode read(ResultActions result) throws Exception {
        return objectMapper.readTree(result.andReturn().getResponse().getContentAsString());
    }
}
