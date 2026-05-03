package com.eventmgmt.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * Concrete subclass of User representing an event creator and manager.
 *
 * OOP Role: CHILD in the Inheritance hierarchy (Organizer IS-A User).
 *           Also participates in Aggregation with Event — an Organizer HAS-A
 *           collection of Events, but Events can survive without their Organizer.
 */
@Entity
@Table(name = "organizers")
@DiscriminatorValue("ORGANIZER")
@PrimaryKeyJoinColumn(name = "user_id")
@Getter
@Setter
@NoArgsConstructor
public class Organizer extends User {

    @Column(nullable = false)
    private String organizationName;

    @Column(nullable = false)
    private String bankAccountNumber;

    /**
     * Aggregation: Organizer HAS-A list of Events.
     * CascadeType is intentionally NOT set to ALL/REMOVE — if an Organizer is
     * deleted, their Events remain in the database. This is the Aggregation rule.
     * The FK on the Event side will be set to NULL via @JoinColumn(nullable=true).
     */
    @OneToMany(mappedBy = "organizer", cascade = {CascadeType.PERSIST, CascadeType.MERGE}, fetch = FetchType.LAZY)
    private List<Event> managedEvents = new ArrayList<>();

    public Organizer(String fullName, String email, String passwordHash,
                     String phone, String organizationName, String bankAccountNumber) {
        super(fullName, email, passwordHash, phone);
        this.organizationName  = organizationName;
        this.bankAccountNumber = bankAccountNumber;
    }

    @Override
    public String getRole() {
        return "ORGANIZER";
    }

    /** Convenience helper that maintains bidirectional consistency. */
    public void addEvent(Event event) {
        managedEvents.add(event);
        event.setOrganizer(this);
    }

    /** Remove event from organizer's list without deleting the Event. */
    public void removeEvent(Event event) {
        managedEvents.remove(event);
        event.setOrganizer(null);
    }
}
