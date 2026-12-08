package io.github.pati97084.booking.common;

/**
 * The request conflicts with the current state of the system, for example a
 * duplicate code or no remaining inventory. Mapped to HTTP 409.
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
