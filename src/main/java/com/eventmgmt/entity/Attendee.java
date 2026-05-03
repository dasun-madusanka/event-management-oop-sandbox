package com.eventmgmt.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * Concrete subclass of User representing a ticket-buying participant.
 *
 * OOP Role: CHILD in the Inheritance hierarchy (Attendee IS-A User).
 *           Also participates in Composition — owns a collection of Ticket objects
 *           that are booked under their name (via TicketRepository queries).
 */
@Entity
@Table(name = "attendees")
@DiscriminatorValue("ATTENDEE")
@PrimaryKeyJoinColumn(name = "user_id")
@Getter
@Setter
@NoArgsConstructor
public class Attendee extends User {

    /**
     * Loyalty / wallet balance — Attendee-specific field not present on base User.
     */
    @Column(nullable = false)
    private double walletBalance;

    /**
     * Tickets booked by this attendee.
     * mappedBy="attendee" means Ticket owns the FK; we just navigate from here.
     * CascadeType.ALL + orphanRemoval ensures that if we ever remove an Attendee
     * their dangling ticket references are cleaned up.
     *
     * NOTE: The true Composition lifecycle constraint (Ticket cannot exist without Event)
     * is enforced on the Event side. Here we model the ownership association only.
     */
    @OneToMany(mappedBy = "attendee", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<Ticket> bookedTickets = new ArrayList<>();

    public Attendee(String fullName, String email, String passwordHash, String phone, double walletBalance) {
        super(fullName, email, passwordHash, phone);
        this.walletBalance = walletBalance;
    }

    @Override
    public String getRole() {
        return "ATTENDEE";
    }
}
