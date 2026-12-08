package io.github.pati97084.booking.review;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Published reviews of one hotel, aggregated.
 *
 * @param distribution number of reviews per star rating, from 5 down to 1
 * @param averageRating mean overall rating to one decimal place, null without reviews
 */
public record RatingSummary(
        Long hotelId,
        long reviewCount,
        Double averageRating,
        Map<Integer, Long> distribution,
        Double averageCleanliness,
        Double averageService,
        Double averageLocation) {

    public static RatingSummary of(Long hotelId, Map<Integer, Long> countsByRating, Double cleanliness,
                                   Double service, Double location) {
        Map<Integer, Long> distribution = new LinkedHashMap<>();
        long count = 0;
        long sum = 0;
        for (int stars = 5; stars >= 1; stars--) {
            long n = countsByRating.getOrDefault(stars, 0L);
            distribution.put(stars, n);
            count += n;
            sum += n * stars;
        }
        Double average = count == 0 ? null : oneDecimal((double) sum / count);
        return new RatingSummary(hotelId, count, average, Collections.unmodifiableMap(distribution),
                oneDecimal(cleanliness), oneDecimal(service), oneDecimal(location));
    }

    private static Double oneDecimal(Double value) {
        return value == null ? null : Math.round(value * 10) / 10.0;
    }
}
