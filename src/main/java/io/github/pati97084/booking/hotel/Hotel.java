package io.github.pati97084.booking.hotel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "hotels")
public class Hotel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 80)
    private String city;

    @Column(nullable = false, length = 200)
    private String address;

    @Column(name = "star_rating", nullable = false)
    private int starRating;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Hotel() {
    }

    public Hotel(String name, String city, String address, int starRating) {
        this.name = name;
        this.city = city;
        this.address = address;
        this.starRating = starRating;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getCity() {
        return city;
    }

    public String getAddress() {
        return address;
    }

    public int getStarRating() {
        return starRating;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
