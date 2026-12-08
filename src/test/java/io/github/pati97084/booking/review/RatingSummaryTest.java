package io.github.pati97084.booking.review;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;

class RatingSummaryTest {

    @Test
    void averagesAndFillsTheDistribution() {
        RatingSummary summary = RatingSummary.of(7L, Map.of(5, 2L, 4, 1L, 1, 1L), 4.333, null, 3.75);

        assertThat(summary.reviewCount()).isEqualTo(4);
        // (5 + 5 + 4 + 1) / 4 = 3.75
        assertThat(summary.averageRating()).isEqualTo(3.8);
        assertThat(summary.distribution()).containsExactly(
                Map.entry(5, 2L), Map.entry(4, 1L), Map.entry(3, 0L), Map.entry(2, 0L), Map.entry(1, 1L));
        assertThat(summary.averageCleanliness()).isEqualTo(4.3);
        assertThat(summary.averageService()).isNull();
        assertThat(summary.averageLocation()).isEqualTo(3.8);
    }

    @Test
    void noReviewsMeansNoAverage() {
        RatingSummary summary = RatingSummary.of(7L, Map.of(), null, null, null);

        assertThat(summary.reviewCount()).isZero();
        assertThat(summary.averageRating()).isNull();
        assertThat(summary.distribution()).hasSize(5).containsValue(0L);
    }

    @Test
    void reviewerNamesAreShortened() {
        assertThat(ReviewResponse.displayName("Sam Carter")).isEqualTo("Sam C.");
        assertThat(ReviewResponse.displayName("  ana maria lopez ")).isEqualTo("ana L.");
        assertThat(ReviewResponse.displayName("Cher")).isEqualTo("Cher");
        assertThat(ReviewResponse.displayName(" ")).isEqualTo("Guest");
    }
}
