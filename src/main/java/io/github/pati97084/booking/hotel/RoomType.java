package io.github.pati97084.booking.hotel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * A category of room within a hotel (for example "Deluxe King"). Inventory is
 * tracked per room type rather than per physical room: {@code totalRooms} is the
 * number of rooms of this type that can be sold for any night.
 */
@Entity
@Table(name = "room_types")
public class RoomType {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "hotel_id", nullable = false)
    private Hotel hotel;

    @Column(nullable = false, length = 20)
    private String code;

    @Column(nullable = false, length = 80)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(nullable = false)
    private int capacity;

    @Column(name = "total_rooms", nullable = false)
    private int totalRooms;

    @Column(name = "base_rate", nullable = false, precision = 10, scale = 2)
    private BigDecimal baseRate;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected RoomType() {
    }

    public RoomType(Hotel hotel, String code, String name, String description,
                    int capacity, int totalRooms, BigDecimal baseRate) {
        this.hotel = hotel;
        this.code = code;
        this.name = name;
        this.description = description;
        this.capacity = capacity;
        this.totalRooms = totalRooms;
        this.baseRate = baseRate;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public boolean canAccommodate(int guests) {
        return guests >= 1 && guests <= capacity;
    }

    public void deactivate() {
        this.active = false;
    }

    public Long getId() {
        return id;
    }

    public Hotel getHotel() {
        return hotel;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public int getCapacity() {
        return capacity;
    }

    public int getTotalRooms() {
        return totalRooms;
    }

    public BigDecimal getBaseRate() {
        return baseRate;
    }

    public boolean isActive() {
        return active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
