package io.github.pati97084.booking.common;

/**
 * The request is well-formed but breaks a business rule, such as checking in
 * before the arrival date. Mapped to HTTP 422.
 */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
