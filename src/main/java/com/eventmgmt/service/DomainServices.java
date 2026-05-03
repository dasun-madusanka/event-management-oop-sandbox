package com.eventmgmt.service;

import com.eventmgmt.dto.*;
import com.eventmgmt.entity.*;
import com.eventmgmt.exception.*;
import com.eventmgmt.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

// =============================================================================
//  SERVICE LAYER — Domain services for each aggregate
// =============================================================================

// -----------------------------------------------------------------------------
// EventService
// -----------------------------------------------------------------------------

/**
 * Business logic for Event lifecycle management.
 * Called by EventController.
 */
@Service
@Transactional
class EventService {

    private final EventRepository eventRepository;
    private final OrganizerRepository organizerRepository;
    private final EventCatalogRepository catalogRepository;

    EventService(EventRepository eventRepository,
                 OrganizerRepository organizerRepository,
                 EventCatalogRepository catalogRepository) {
        this.eventRepository     = eventRepository;
        this.organizerRepository = organizerRepository;
        this.catalogRepository   = catalogRepository;
    }

    public EventResponse createEvent(EventRequest request) {
        Event event = new Event(
                request.title(), request.description(), request.venue(),
                request.startDateTime(), request.endDateTime(),
                request.totalCapacity(), request.ticketPrice()
        );

        if (request.organizerId() != null) {
            Organizer organizer = organizerRepository.findById(request.organizerId())
                    .orElseThrow(() -> new ResourceNotFoundException("Organizer not found: " + request.organizerId()));
            organizer.addEvent(event);  // maintains bidirectional link
        }

        if (request.catalogId() != null) {
            EventCatalog catalog = catalogRepository.findById(request.catalogId())
                    .orElseThrow(() -> new ResourceNotFoundException("Catalog not found: " + request.catalogId()));
            catalog.addEvent(event);    // maintains bidirectional link
        }

        return mapToResponse(eventRepository.save(event));
    }

    @Transactional(readOnly = true)
    public EventResponse getEventById(Long id) {
        return eventRepository.findById(id)
                .map(this::mapToResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found: " + id));
    }

    @Transactional(readOnly = true)
    public List<EventResponse> getAllEvents() {
        return eventRepository.findAll().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<EventResponse> getAvailableEvents() {
        return eventRepository.findAvailableEvents().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    public EventResponse updateEvent(Long id, EventRequest request) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found: " + id));

        event.setTitle(request.title());
        event.setDescription(request.description());
        event.setVenue(request.venue());
        event.setStartDateTime(request.startDateTime());
        event.setEndDateTime(request.endDateTime());
        event.setTotalCapacity(request.totalCapacity());
        event.setTicketPrice(request.ticketPrice());

        return mapToResponse(eventRepository.save(event));
    }

    /**
     * Deletes an event.
     * COMPOSITION is enforced here: JPA cascade = ALL on Event.tickets means
     * all Ticket rows for this event are deleted automatically by JPA before
     * the Event row itself is removed.
     */
    public void deleteEvent(Long id) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found: " + id));
        eventRepository.delete(event);   // cascades to Tickets (Composition)
    }

    private EventResponse mapToResponse(Event e) {
        return new EventResponse(
                e.getId(), e.getTitle(), e.getDescription(), e.getVenue(),
                e.getStartDateTime(), e.getEndDateTime(),
                e.getTotalCapacity(), e.getBookedCount(), e.availableSeats(),
                e.getTicketPrice(),
                e.getOrganizer() != null ? e.getOrganizer().getId() : null,
                e.getCatalog()   != null ? e.getCatalog().getId()   : null
        );
    }
}

// -----------------------------------------------------------------------------
// EventCatalogService
// -----------------------------------------------------------------------------

/**
 * Manages EventCatalog lifecycle.
 * Enforces the Aggregation rule: deleting a catalog must NOT delete its events.
 */
@Service
@Transactional
class EventCatalogService {

    private final EventCatalogRepository catalogRepository;

    EventCatalogService(EventCatalogRepository catalogRepository) {
        this.catalogRepository = catalogRepository;
    }

    public EventCatalogResponse createCatalog(EventCatalogRequest request) {
        EventCatalog catalog = new EventCatalog(request.name(), request.description());
        return mapToResponse(catalogRepository.save(catalog));
    }

    @Transactional(readOnly = true)
    public EventCatalogResponse getCatalogById(Long id) {
        return catalogRepository.findById(id)
                .map(this::mapToResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Catalog not found: " + id));
    }

    @Transactional(readOnly = true)
    public List<EventCatalogResponse> getAllCatalogs() {
        return catalogRepository.findAll().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    /**
     * Deletes the catalog.
     * AGGREGATION is enforced here:
     *   1. @PreRemove on EventCatalog sets all event.catalog = null before deletion.
     *   2. No CascadeType.REMOVE on the @OneToMany means Events are NOT deleted.
     *   3. The Event rows survive with catalog_id = NULL.
     */
    public void deleteCatalog(Long id) {
        EventCatalog catalog = catalogRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Catalog not found: " + id));
        // @PreRemove callback on EventCatalog will detach events automatically
        catalogRepository.delete(catalog);
    }

    private EventCatalogResponse mapToResponse(EventCatalog c) {
        List<Long> eventIds = c.getEvents().stream()
                .map(Event::getId)
                .collect(Collectors.toList());
        return new EventCatalogResponse(c.getId(), c.getName(), c.getDescription(), eventIds);
    }
}

// -----------------------------------------------------------------------------
// AttendeeService
// -----------------------------------------------------------------------------

@Service
@Transactional
class AttendeeService {

    private final AttendeeRepository attendeeRepository;

    AttendeeService(AttendeeRepository attendeeRepository) {
        this.attendeeRepository = attendeeRepository;
    }

    public AttendeeResponse registerAttendee(AttendeeRequest request) {
        if (attendeeRepository.findByEmail(request.email()).isPresent()) {
            throw new InvalidTicketOperationException("Email already registered: " + request.email());
        }
        Attendee attendee = new Attendee(
                request.fullName(), request.email(), request.passwordHash(),
                request.phone(), request.walletBalance()
        );
        return mapToResponse(attendeeRepository.save(attendee));
    }

    @Transactional(readOnly = true)
    public AttendeeResponse getAttendeeById(Long id) {
        return attendeeRepository.findById(id)
                .map(this::mapToResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Attendee not found: " + id));
    }

    @Transactional(readOnly = true)
    public List<AttendeeResponse> getAllAttendees() {
        return attendeeRepository.findAll().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    public void deleteAttendee(Long id) {
        Attendee attendee = attendeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Attendee not found: " + id));
        attendeeRepository.delete(attendee);
    }

    private AttendeeResponse mapToResponse(Attendee a) {
        return new AttendeeResponse(
                a.getId(), a.getFullName(), a.getEmail(),
                a.getPhone(), a.getWalletBalance(), a.getRole()
        );
    }
}

// -----------------------------------------------------------------------------
// OrganizerService
// -----------------------------------------------------------------------------

@Service
@Transactional
class OrganizerService {

    private final OrganizerRepository organizerRepository;

    OrganizerService(OrganizerRepository organizerRepository) {
        this.organizerRepository = organizerRepository;
    }

    public OrganizerResponse registerOrganizer(OrganizerRequest request) {
        Organizer organizer = new Organizer(
                request.fullName(), request.email(), request.passwordHash(),
                request.phone(), request.organizationName(), request.bankAccountNumber()
        );
        return mapToResponse(organizerRepository.save(organizer));
    }

    @Transactional(readOnly = true)
    public OrganizerResponse getOrganizerById(Long id) {
        return organizerRepository.findById(id)
                .map(this::mapToResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Organizer not found: " + id));
    }

    @Transactional(readOnly = true)
    public List<OrganizerResponse> getAllOrganizers() {
        return organizerRepository.findAll().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    private OrganizerResponse mapToResponse(Organizer o) {
        return new OrganizerResponse(
                o.getId(), o.getFullName(), o.getEmail(),
                o.getPhone(), o.getOrganizationName(), o.getRole()
        );
    }
}
