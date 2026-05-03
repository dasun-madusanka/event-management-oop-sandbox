package com.eventmgmt.controller;

import com.eventmgmt.dto.*;
import com.eventmgmt.service.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// =============================================================================
//  CONTROLLER LAYER
//  Each controller is a thin HTTP adapter — validation + delegation only.
//  All business logic lives in the corresponding Service class.
// =============================================================================

// -----------------------------------------------------------------------------
// EventController
// -----------------------------------------------------------------------------

/**
 * CRUD endpoints for Event management.
 * Note: DELETE /api/events/{id} enforces COMPOSITION by cascading to Tickets.
 */
@RestController
@RequestMapping("/api/events")
class EventController {

    private final EventService eventService;

    EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @PostMapping
    public ResponseEntity<EventResponse> createEvent(@Valid @RequestBody EventRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(eventService.createEvent(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<EventResponse> getEvent(@PathVariable Long id) {
        return ResponseEntity.ok(eventService.getEventById(id));
    }

    @GetMapping
    public ResponseEntity<List<EventResponse>> getAllEvents() {
        return ResponseEntity.ok(eventService.getAllEvents());
    }

    /** Returns only events that still have available seats. */
    @GetMapping("/available")
    public ResponseEntity<List<EventResponse>> getAvailableEvents() {
        return ResponseEntity.ok(eventService.getAvailableEvents());
    }

    @PutMapping("/{id}")
    public ResponseEntity<EventResponse> updateEvent(
            @PathVariable Long id,
            @Valid @RequestBody EventRequest request) {
        return ResponseEntity.ok(eventService.updateEvent(id, request));
    }

    /**
     * Deletes an event AND all its tickets (Composition).
     * The cascade is handled transparently by JPA via Event.tickets cascade=ALL.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteEvent(@PathVariable Long id) {
        eventService.deleteEvent(id);
        return ResponseEntity.noContent().build();
    }
}

// -----------------------------------------------------------------------------
// EventCatalogController
// -----------------------------------------------------------------------------

/**
 * CRUD endpoints for EventCatalog.
 * Note: DELETE /api/catalogs/{id} enforces AGGREGATION — events survive.
 */
@RestController
@RequestMapping("/api/catalogs")
class EventCatalogController {

    private final EventCatalogService catalogService;

    EventCatalogController(EventCatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @PostMapping
    public ResponseEntity<EventCatalogResponse> createCatalog(
            @Valid @RequestBody EventCatalogRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalogService.createCatalog(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<EventCatalogResponse> getCatalog(@PathVariable Long id) {
        return ResponseEntity.ok(catalogService.getCatalogById(id));
    }

    @GetMapping
    public ResponseEntity<List<EventCatalogResponse>> getAllCatalogs() {
        return ResponseEntity.ok(catalogService.getAllCatalogs());
    }

    /**
     * Deletes the catalog but leaves its events intact (Aggregation).
     * After this call, the events exist with catalog_id = NULL.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCatalog(@PathVariable Long id) {
        catalogService.deleteCatalog(id);
        return ResponseEntity.noContent().build();
    }
}

// -----------------------------------------------------------------------------
// AttendeeController
// -----------------------------------------------------------------------------

@RestController
@RequestMapping("/api/attendees")
class AttendeeController {

    private final AttendeeService attendeeService;

    AttendeeController(AttendeeService attendeeService) {
        this.attendeeService = attendeeService;
    }

    @PostMapping
    public ResponseEntity<AttendeeResponse> register(@Valid @RequestBody AttendeeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(attendeeService.registerAttendee(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<AttendeeResponse> getAttendee(@PathVariable Long id) {
        return ResponseEntity.ok(attendeeService.getAttendeeById(id));
    }

    @GetMapping
    public ResponseEntity<List<AttendeeResponse>> getAllAttendees() {
        return ResponseEntity.ok(attendeeService.getAllAttendees());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteAttendee(@PathVariable Long id) {
        attendeeService.deleteAttendee(id);
        return ResponseEntity.noContent().build();
    }
}

// -----------------------------------------------------------------------------
// OrganizerController
// -----------------------------------------------------------------------------

@RestController
@RequestMapping("/api/organizers")
class OrganizerController {

    private final OrganizerService organizerService;

    OrganizerController(OrganizerService organizerService) {
        this.organizerService = organizerService;
    }

    @PostMapping
    public ResponseEntity<OrganizerResponse> register(@Valid @RequestBody OrganizerRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(organizerService.registerOrganizer(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrganizerResponse> getOrganizer(@PathVariable Long id) {
        return ResponseEntity.ok(organizerService.getOrganizerById(id));
    }

    @GetMapping
    public ResponseEntity<List<OrganizerResponse>> getAllOrganizers() {
        return ResponseEntity.ok(organizerService.getAllOrganizers());
    }
}
