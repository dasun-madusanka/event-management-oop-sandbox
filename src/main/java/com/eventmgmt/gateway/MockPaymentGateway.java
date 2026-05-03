package com.eventmgmt.gateway;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Mock implementation of PaymentGateway for development and testing.
 *
 * OOP Role: CONCRETE implementation of the PaymentGateway interface.
 *   Activated only when the "mock" or "dev" Spring profile is active.
 *   Replace with StripePaymentGateway, PayPalPaymentGateway, etc. in production.
 *
 * @Profile ensures only one implementation is loaded at runtime —
 *   a classic Strategy pattern enabled by Spring's IoC container.
 */
@Component
@Profile({"mock", "dev", "test", "default"})
public class MockPaymentGateway implements PaymentGateway {

    private static final Logger log = LoggerFactory.getLogger(MockPaymentGateway.class);

    /**
     * Simulates a payment charge.
     * In this mock:
     *   - Amounts > 10,000 are rejected (simulate card limit).
     *   - Everything else succeeds with a generated transaction ID.
     */
    @Override
    public PaymentResult charge(String attendeeEmail, double amountInUSD, String description) {
        log.info("[MockPaymentGateway] Charging ${} to {} for: {}", amountInUSD, attendeeEmail, description);

        if (amountInUSD > 10_000.0) {
            log.warn("[MockPaymentGateway] Charge rejected: amount exceeds mock limit");
            return PaymentResult.failure("Amount exceeds card limit");
        }

        String transactionId = "MOCK-TXN-" + UUID.randomUUID().toString().toUpperCase().substring(0, 12);
        log.info("[MockPaymentGateway] Charge successful. TransactionId={}", transactionId);
        return PaymentResult.success(transactionId);
    }

    @Override
    public boolean refund(String transactionId) {
        log.info("[MockPaymentGateway] Refunding transaction: {}", transactionId);
        // Always succeeds in the mock
        return true;
    }
}
