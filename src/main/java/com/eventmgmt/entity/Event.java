package com.eventmgmt.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Core domain object representing a scheduled event.
 *
 * OOP Roles:
 *  - PART-OF EventCatalog via Aggregation  → Event survives catalog deletion.
 *  - WHOLE   in Composition with Ticket    → Ticket cannot exist without Event.
 *                                             Deleting Event cascades to all its Tickets.
 */
@Entity
@Table(name = "events")
@Getter
@Setter
@NoArgsConstructor
public class Event {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(length = 2000)
    private String description;

    @Column(nullable = false)
    private String venue;

    @Column(nullable = false)
    private LocalDateTime startDateTime;

    @Column(nullable = false)
    private LocalDateTime endDateTime;

    @Column(nullable = false)
    private int totalCapacity;

    @Column(nullable = false)
    private int bookedCount;

    @Column(nullable = false)
    private double ticketPrice;

    // -------------------------------------------------------------------------
    // Aggregation side: Event →(many-to-one)→ EventCatalog
    // FK is nullable so that when an EventCatalog is deleted the Event row
    // keeps its data with a NULL catalog_id — this is the Aggregation behaviour.
    // -------------------------------------------------------------------------
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "catalog_id", nullable = true)
    private EventCatalog catalog;

    // -------------------------------------------------------------------------
    // Aggregation side: Event →(many-to-one)→ Organizer
    // Also nullable for the same reason (organizer removal ≠ event deletion).
    // -------------------------------------------------------------------------
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "organizer_id", nullable = true)
    private Organizer organizer;

    // -------------------------------------------------------------------------
    // COMPOSITION: Event (1) ←→ (many) Ticket
    // cascade = ALL   → Tickets are created/updated/deleted with their Event.
    // orphanRemoval   → A Ticket removed from this list is deleted from the DB.
    // Together these two settings enforce "Ticket cannot exist without Event".
    // -------------------------------------------------------------------------
    @OneToMany(mappedBy = "event", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<Ticket> tickets = new ArrayList<>();

    public Event(String title, String description, String venue,
                 LocalDateTime startDateTime, LocalDateTime endDateTime,
                 int totalCapacity, double ticketPrice) {
        this.title         = title;
        this.description   = description;
        this.venue         = venue;
        this.startDateTime = startDateTime;
        this.endDateTime   = endDateTime;
        this.totalCapacity = totalCapacity;
        this.ticketPrice   = ticketPrice;
        this.bookedCount   = 0;
    }

    // -------------------------------------------------------------------------
    // Domain logic — keep invariants inside the aggregate root
    // -------------------------------------------------------------------------

    /** Returns remaining available seats. */
    public int availableSeats() {
        return totalCapacity - bookedCount;
    }

    /** @return true if at least one seat is still available. */
    public boolean hasAvailableCapacity() {
        return bookedCount < totalCapacity;
    }

    /**
     * Adds a ticket to this event, enforcing the composition invariant.
     * Called by BookingService after payment succeeds.
     */
    public void addTicket(Ticket ticket) {
        tickets.add(ticket);
        ticket.setEvent(this);
        bookedCount++;
    }

    /**
     * Removes a ticket (e.g., on cancellation).
     * orphanRemoval=true means the Ticket row is deleted automatically.
     */
    public void removeTicket(Ticket ticket) {
        tickets.remove(ticket);
        ticket.setEvent(null);
        if (bookedCount > 0) bookedCount--;
    }
}
