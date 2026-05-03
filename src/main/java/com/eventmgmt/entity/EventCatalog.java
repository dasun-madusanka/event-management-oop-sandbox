package com.eventmgmt.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * A named grouping / catalogue of Events (e.g., "Summer 2025 Festival Series").
 *
 * OOP Role: WHOLE in an Aggregation relationship with Event.
 *   - EventCatalog HAS-A collection of Event objects.
 *   - The Events are independent objects that can exist without this catalog.
 *   - Deleting an EventCatalog must NOT delete its Events; it only NULLs their
 *     catalog_id foreign key. This is achieved by:
 *       1. NOT using CascadeType.REMOVE or CascadeType.ALL on the @OneToMany.
 *       2. Setting @JoinColumn(nullable = true) on the Event side.
 *       3. Using @SQLDelete / @PreRemove to detach events before catalog deletion.
 *
 * This is the defining difference between Aggregation and Composition in JPA.
 */
@Entity
@Table(name = "event_catalogs")
@Getter
@Setter
@NoArgsConstructor
public class EventCatalog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(length = 1000)
    private String description;

    /**
     * AGGREGATION mapping.
     * CascadeType.PERSIST and MERGE allow adding/updating events through the catalog,
     * but REMOVE is deliberately excluded — catalog deletion must not cascade to events.
     *
     * orphanRemoval = false  → removing an Event from this list does NOT delete it.
     */
    @OneToMany(mappedBy = "catalog",
               cascade   = {CascadeType.PERSIST, CascadeType.MERGE},
               fetch     = FetchType.LAZY)
    private List<Event> events = new ArrayList<>();

    public EventCatalog(String name, String description) {
        this.name        = name;
        this.description = description;
    }

    /**
     * Adds an event to this catalog, maintaining bidirectional consistency.
     * Does NOT transfer ownership in the lifecycle sense.
     */
    public void addEvent(Event event) {
        events.add(event);
        event.setCatalog(this);
    }

    /**
     * Detaches an event from this catalog without deleting it.
     * The Event will remain in the DB with a NULL catalog_id.
     */
    public void removeEvent(Event event) {
        events.remove(event);
        event.setCatalog(null);
    }

    /**
     * Called by EventCatalogService BEFORE deletion to detach all events.
     * This is the programmatic enforcement of the Aggregation rule:
     *   "When a catalog is deleted, its events survive."
     */
    @PreRemove
    private void detachEventsBeforeDelete() {
        for (Event event : events) {
            event.setCatalog(null);
        }
        events.clear();
    }
}
