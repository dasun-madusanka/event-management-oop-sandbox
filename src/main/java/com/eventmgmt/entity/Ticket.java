package com.eventmgmt.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Represents a single purchased ticket for a specific event.
 *
 * OOP Role: PART in the Composition relationship with Event.
 *   - A Ticket cannot exist without an Event (enforced at DB level via NOT NULL FK
 *     and at ORM level via Event.tickets cascade = ALL + orphanRemoval = true).
 *   - When its parent Event is deleted, this row is deleted automatically.
 *
 * The Ticket also holds a many-to-one reference to the Attendee who purchased it.
 * This is a simple Association (not Composition) because an Attendee can survive
 * ticket deletion.
 */
@Entity
@Table(name = "tickets")
@Getter
@Setter
@NoArgsConstructor
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Human-readable ticket reference sent to the attendee.
     * Generated once at booking time.
     */
    @Column(nullable = false, unique = true)
    private String ticketReference;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TicketStatus status;

    @Column(nullable = false)
    private double amountPaid;

    @Column(nullable = false)
    private LocalDateTime purchasedAt;

    // -------------------------------------------------------------------------
    // COMPOSITION side: Ticket →(many-to-one)→ Event
    // nullable = false enforces DB-level constraint: no orphan tickets.
    // -------------------------------------------------------------------------
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    // -------------------------------------------------------------------------
    // Association: Ticket →(many-to-one)→ Attendee
    // -------------------------------------------------------------------------
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "attendee_id", nullable = false)
    private Attendee attendee;

    /** Payment transaction ID returned by the PaymentGateway. */
    @Column(nullable = false)
    private String paymentTransactionId;

    /**
     * Factory constructor used by BookingService.
     * Generates a UUID-based ticket reference automatically.
     */
    public Ticket(Event event, Attendee attendee, double amountPaid, String paymentTransactionId) {
        this.event                = event;
        this.attendee             = attendee;
        this.amountPaid           = amountPaid;
        this.paymentTransactionId = paymentTransactionId;
        this.ticketReference      = "TKT-" + UUID.randomUUID().toString().toUpperCase().substring(0, 8);
        this.status               = TicketStatus.CONFIRMED;
        this.purchasedAt          = LocalDateTime.now();
    }

    public enum TicketStatus {
        CONFIRMED, CANCELLED, USED
    }
}
