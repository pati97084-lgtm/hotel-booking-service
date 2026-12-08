package io.github.pati97084.booking.review;

import io.github.pati97084.booking.common.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Reviews")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @PostMapping("/api/bookings/{reference}/review")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Review a completed stay")
    public ReviewResponse create(@PathVariable String reference, @Valid @RequestBody CreateReviewRequest request) {
        return reviewService.create(reference, request);
    }

    @GetMapping("/api/bookings/{reference}/review")
    @Operation(summary = "Get the review written for a booking")
    public ReviewResponse getForBooking(@PathVariable String reference) {
        return reviewService.getForBooking(reference);
    }

    @GetMapping("/api/hotels/{hotelId}/reviews")
    @Operation(summary = "Published reviews of a hotel")
    public PageResponse<ReviewResponse> listForHotel(
            @PathVariable Long hotelId,
            @RequestParam(defaultValue = "1") int minRating,
            @RequestParam(defaultValue = "NEWEST") ReviewSort sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return reviewService.listForHotel(hotelId, minRating, sort, page, size);
    }

    @GetMapping("/api/hotels/{hotelId}/rating-summary")
    @Operation(summary = "Average rating, star distribution and category scores")
    public RatingSummary summary(@PathVariable Long hotelId) {
        return reviewService.summary(hotelId);
    }

    @PutMapping("/api/reviews/{reviewId}/reply")
    @Operation(summary = "Add or replace the hotel's public reply")
    public ReviewResponse reply(@PathVariable Long reviewId, @Valid @RequestBody ReplyRequest request) {
        return reviewService.reply(reviewId, request);
    }

    @PostMapping("/api/reviews/{reviewId}/hide")
    @Operation(summary = "Hide a review that breaks the content guidelines")
    public ReviewResponse hide(@PathVariable Long reviewId, @Valid @RequestBody ModerationRequest request) {
        return reviewService.hide(reviewId, request);
    }

    @PostMapping("/api/reviews/{reviewId}/publish")
    @Operation(summary = "Make a hidden review visible again")
    public ReviewResponse publish(@PathVariable Long reviewId) {
        return reviewService.publish(reviewId);
    }
}
