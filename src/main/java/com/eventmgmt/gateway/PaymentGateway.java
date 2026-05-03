package com.eventmgmt.gateway;

/**
 * Abstraction for payment processing.
 *
 * OOP Role: Interface used as a dependency in BookingService (Dependency Inversion).
 *   BookingService depends on THIS abstraction, not on any concrete payment provider.
 *   Swap Stripe → PayPal → Mock by changing only the Spring bean wiring.
 */
public interface PaymentGateway {

    /**
     * Attempts to charge the given amount against the attendee's payment method.
     *
     * @param attendeeEmail  identifies the payer
     * @param amountInUSD    amount to charge
     * @param description    human-readable charge description (e.g., "Ticket for Summer Fest")
     * @return PaymentResult containing success flag and a transaction reference
     */
    PaymentResult charge(String attendeeEmail, double amountInUSD, String description);

    /**
     * Refunds a previously processed transaction.
     *
     * @param transactionId  the ID returned by a prior successful charge
     * @return true if the refund was accepted
     */
    boolean refund(String transactionId);

    // -------------------------------------------------------------------------
    // Value object returned by charge()
    // -------------------------------------------------------------------------
    record PaymentResult(boolean success, String transactionId, String errorMessage) {

        /** Convenience factory for a successful payment. */
        public static PaymentResult success(String transactionId) {
            return new PaymentResult(true, transactionId, null);
        }

        /** Convenience factory for a failed payment. */
        public static PaymentResult failure(String reason) {
            return new PaymentResult(false, null, reason);
        }
    }
}
