package com.eventmgmt.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

// =============================================================================
// Domain-specific exception hierarchy — all extend RuntimeException so Spring
// MVC can map them to HTTP responses via @ResponseStatus or @ControllerAdvice.
// =============================================================================

/**
 * Thrown when a requested resource is not found in the database.
 * Maps to HTTP 404.
 */
@ResponseStatus(HttpStatus.NOT_FOUND)
class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) { super(message); }
}

/**
 * Thrown when an event has no remaining capacity.
 * Maps to HTTP 409 (Conflict).
 */
@ResponseStatus(HttpStatus.CONFLICT)
class EventCapacityExceededException extends RuntimeException {
    public EventCapacityExceededException(String message) { super(message); }
}

/**
 * Thrown when the payment gateway declines a charge.
 * Maps to HTTP 402 (Payment Required).
 */
@ResponseStatus(HttpStatus.PAYMENT_REQUIRED)
class PaymentFailedException extends RuntimeException {
    private final String gatewayReason;

    public PaymentFailedException(String message, String gatewayReason) {
        super(message);
        this.gatewayReason = gatewayReason;
    }

    public String getGatewayReason() { return gatewayReason; }
}

/**
 * Thrown for illegal state transitions (e.g., cancelling an already-used ticket).
 * Maps to HTTP 400 (Bad Request).
 */
@ResponseStatus(HttpStatus.BAD_REQUEST)
class InvalidTicketOperationException extends RuntimeException {
    public InvalidTicketOperationException(String message) { super(message); }
}
