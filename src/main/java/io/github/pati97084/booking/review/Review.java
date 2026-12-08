package io.github.pati97084.booking.review;

import io.github.pati97084.booking.booking.Booking;
import io.github.pati97084.booking.guest.Guest;
import io.github.pati97084.booking.hotel.Hotel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;

/**
 * A guest's review of a completed stay. Exactly one review per booking; the hotel and
 * guest are copied from the booking so listings do not have to join through it.
 */
@Entity
@Table(name = "reviews")
public class Review {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false, unique = true)
    private Booking booking;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "hotel_id", nullable = false)
    private Hotel hotel;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "guest_id", nullable = false)
    private Guest guest;

    @Column(nullable = false)
    private int rating;

    @Column(name = "cleanliness_rating")
    private Integer cleanlinessRating;

    @Column(name = "service_rating")
    private Integer serviceRating;

    @Column(name = "location_rating")
    private Integer locationRating;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(length = 4000)
    private String body;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReviewStatus status;

    @Column(name = "hidden_reason", length = 300)
    private String hiddenReason;

    @Column(name = "hotel_reply", length = 2000)
    private String hotelReply;

    @Column(name = "replied_at")
    private Instant repliedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    private long version;

    protected Review() {
    }

    public Review(Booking booking, int rating, Integer cleanlinessRating, Integer serviceRating,
                  Integer locationRating, String title, String body, Instant now) {
        this.booking = booking;
        this.hotel = booking.getRoomType().getHotel();
        this.guest = booking.getGuest();
        this.rating = rating;
        this.cleanlinessRating = cleanlinessRating;
        this.serviceRating = serviceRating;
        this.locationRating = locationRating;
        this.title = title;
        this.body = body;
        this.status = ReviewStatus.PUBLISHED;
        this.createdAt = now;
        this.updatedAt = now;
    }

    /** Adds or replaces the hotel's public answer. */
    public void reply(String text, Instant now) {
        this.hotelReply = text;
        this.repliedAt = now;
        this.updatedAt = now;
    }

    public void hide(String reason, Instant now) {
        this.status = ReviewStatus.HIDDEN;
        this.hiddenReason = reason;
        this.updatedAt = now;
    }

    public void publish(Instant now) {
        this.status = ReviewStatus.PUBLISHED;
        this.hiddenReason = null;
        this.updatedAt = now;
    }

    public Long getId() {
        return id;
    }

    public Booking getBooking() {
        return booking;
    }

    public Hotel getHotel() {
        return hotel;
    }

    public Guest getGuest() {
        return guest;
    }

    public int getRating() {
        return rating;
    }

    public Integer getCleanlinessRating() {
        return cleanlinessRating;
    }

    public Integer getServiceRating() {
        return serviceRating;
    }

    public Integer getLocationRating() {
        return locationRating;
    }

    public String getTitle() {
        return title;
    }

    public String getBody() {
        return body;
    }

    public ReviewStatus getStatus() {
        return status;
    }

    public String getHiddenReason() {
        return hiddenReason;
    }

    public String getHotelReply() {
        return hotelReply;
    }

    public Instant getRepliedAt() {
        return repliedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
