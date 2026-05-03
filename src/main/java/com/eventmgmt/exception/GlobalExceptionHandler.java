package com.eventmgmt.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Centralised error handling for the entire API.
 * Translates domain exceptions into structured JSON error responses
 * so no stack traces leak to the client.
 *
 * Architectural role: Cross-cutting concern layer sitting between Controller and client.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNotFound(ResourceNotFoundException ex) {
        log.warn("Resource not found: {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(EventCapacityExceededException.class)
    public ResponseEntity<Map<String, Object>> handleCapacity(EventCapacityExceededException ex) {
        log.warn("Capacity exceeded: {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(PaymentFailedException.class)
    public ResponseEntity<Map<String, Object>> handlePayment(PaymentFailedException ex) {
        log.warn("Payment failed: {} — gateway: {}", ex.getMessage(), ex.getGatewayReason());
        return buildErrorResponse(HttpStatus.PAYMENT_REQUIRED,
                ex.getMessage() + " | Gateway reason: " + ex.getGatewayReason());
    }

    @ExceptionHandler(InvalidTicketOperationException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidOp(InvalidTicketOperationException ex) {
        log.warn("Invalid ticket operation: {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGeneric(Exception ex) {
        log.error("Unhandled exception", ex);
        return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred.");
    }

    private ResponseEntity<Map<String, Object>> buildErrorResponse(HttpStatus status, String message) {
        Map<String, Object> body = Map.of(
                "timestamp", LocalDateTime.now().toString(),
                "status",    status.value(),
                "error",     status.getReasonPhrase(),
                "message",   message
        );
        return ResponseEntity.status(status).body(body);
    }
}
