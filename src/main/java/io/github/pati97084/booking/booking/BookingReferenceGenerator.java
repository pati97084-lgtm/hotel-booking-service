package io.github.pati97084.booking.booking;

import java.security.SecureRandom;
import org.springframework.stereotype.Component;

/**
 * Generates short, human-friendly booking references such as {@code BK7QH2MX9A}.
 * Ambiguous characters (0/O, 1/I) are left out so references can be read over the phone.
 */
@Component
public class BookingReferenceGenerator {

    private static final String PREFIX = "BK";
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int RANDOM_LENGTH = 8;
    private static final int MAX_ATTEMPTS = 5;

    private final SecureRandom random = new SecureRandom();
    private final BookingRepository bookings;

    public BookingReferenceGenerator(BookingRepository bookings) {
        this.bookings = bookings;
    }

    public String next() {
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            String candidate = PREFIX + randomPart();
            if (!bookings.existsByReference(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Could not generate a unique booking reference");
    }

    String randomPart() {
        StringBuilder sb = new StringBuilder(RANDOM_LENGTH);
        for (int i = 0; i < RANDOM_LENGTH; i++) {
            sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }
}
