package io.github.pati97084.booking.review;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * @param windowDays how many days after the check-out date a guest may still write a review
 */
@ConfigurationProperties(prefix = "reviews")
public record ReviewProperties(@DefaultValue("30") int windowDays) {

    public ReviewProperties {
        if (windowDays < 1) {
            throw new IllegalArgumentException("reviews.window-days must be at least 1");
        }
    }
}
