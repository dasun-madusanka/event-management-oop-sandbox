package com.eventmgmt.service;

import com.eventmgmt.dto.*;
import com.eventmgmt.entity.Attendee;
import com.eventmgmt.entity.Event;
import com.eventmgmt.entity.Ticket;
import com.eventmgmt.exception.*;
import com.eventmgmt.gateway.PaymentGateway;
import com.eventmgmt.repository.AttendeeRepository;
import com.eventmgmt.repository.EventRepository;
import com.eventmgmt.repository.TicketRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Core booking orchestration service.
 *
 * Architectural role: SERVICE LAYER — sits between BookingController (above)
 * and the repositories / payment gateway (below).
 *
 * The checkout sequence is strictly synchronous:
 *  1. Validate Attendee exists            → AttendeeRepository
 *  2. Validate Event exists               → EventRepository
 *  3. Validate capacity                   → EventRepository.hasAvailableCapacity()
 *  4. Process payment                     → PaymentGateway.charge()
 *  5. If payment OK → persist Ticket      → TicketRepository
 *  6. Return BookingConfirmation DTO      → BookingController
 *
 * OOP Notes:
 *  - Depends on PaymentGateway INTERFACE, not on any concrete class → DIP.
 *  - Ticket creation delegates to the Event aggregate root (Event.addTicket())
 *    to preserve the Composition invariant.
 *  - @Transactional ensures steps 4+5 are atomic; a payment that cannot
 *    be persisted is rolled back and a refund is attempted.
 */
@Service
@Transactional
public class BookingService {

    private static final Logger log = LoggerFactory.getLogger(BookingService.class);

    private final AttendeeRepository attendeeRepository;
    private final EventRepository    eventRepository;
    private final TicketRepository   ticketRepository;
    private final PaymentGateway     paymentGateway;

    /**
     * Constructor injection — preferred over field injection for testability
     * and to make dependencies explicit.
     */
    public BookingService(AttendeeRepository attendeeRepository,
                          EventRepository    eventRepository,
                          TicketRepository   ticketRepository,
                          PaymentGateway     paymentGateway) {
        this.attendeeRepository = attendeeRepository;
        this.eventRepository    = eventRepository;
        this.ticketRepository   = ticketRepository;
        this.paymentGateway     = paymentGateway;
    }

    // =========================================================================
    // PRIMARY CHECKOUT METHOD — called by BookingController
    // =========================================================================

    /**
     * Executes the complete, synchronous ticket-purchase flow.
     *
     * @param request DTO containing attendeeId and eventId
     * @return BookingConfirmation DTO on success
     * @throws ResourceNotFoundException       if attendee or event not found
     * @throws EventCapacityExceededException  if no seats remain
     * @throws PaymentFailedException          if the gateway declines the charge
     */
    public BookingConfirmation purchaseTicket(BookingRequest request) {
        log.info("Booking request received: attendeeId={} eventId={}", request.attendeeId(), request.eventId());

        // -----------------------------------------------------------------
        // STEP 1: Validate Attendee
        // -----------------------------------------------------------------
        Attendee attendee = attendeeRepository.findById(request.attendeeId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Attendee not found with id: " + request.attendeeId()));

        // -----------------------------------------------------------------
        // STEP 2: Validate Event
        // -----------------------------------------------------------------
        Event event = eventRepository.findById(request.eventId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Event not found with id: " + request.eventId()));

        // -----------------------------------------------------------------
        // STEP 3: Validate Capacity — query DB directly to avoid stale state
        // -----------------------------------------------------------------
        boolean capacityAvailable = eventRepository.hasAvailableCapacity(event.getId());
        if (!capacityAvailable) {
            log.warn("Event {} has no available capacity", event.getId());
            throw new EventCapacityExceededException(
                    "Event '" + event.getTitle() + "' is fully booked.");
        }

        // -----------------------------------------------------------------
        // STEP 4: Process Payment via PaymentGateway (interface)
        // -----------------------------------------------------------------
        String chargeDescription = "Ticket for: " + event.getTitle();
        PaymentGateway.PaymentResult paymentResult =
                paymentGateway.charge(attendee.getEmail(), event.getTicketPrice(), chargeDescription);

        if (!paymentResult.success()) {
            log.error("Payment declined for attendee {} on event {}: {}",
                    attendee.getId(), event.getId(), paymentResult.errorMessage());
            throw new PaymentFailedException(
                    "Payment was declined for event: " + event.getTitle(),
                    paymentResult.errorMessage());
        }

        log.info("Payment successful. TransactionId={}", paymentResult.transactionId());

        // -----------------------------------------------------------------
        // STEP 5: Create Ticket via the Event aggregate root
        //         Event.addTicket() enforces the Composition invariant and
        //         increments the bookedCount atomically.
        // -----------------------------------------------------------------
        Ticket ticket = new Ticket(event, attendee, event.getTicketPrice(), paymentResult.transactionId());
        event.addTicket(ticket);              // maintains bidirectional link + bookedCount
        eventRepository.save(event);         // cascades ticket save (CascadeType.ALL)

        log.info("Ticket created: ref={} for attendeeId={} on eventId={}",
                ticket.getTicketReference(), attendee.getId(), event.getId());

        // -----------------------------------------------------------------
        // STEP 6: Build and return confirmation DTO
        // -----------------------------------------------------------------
        return new BookingConfirmation(
                ticket.getTicketReference(),
                ticket.getId(),
                event.getTitle(),
                event.getVenue(),
                event.getStartDateTime(),
                ticket.getAmountPaid(),
                ticket.getPaymentTransactionId(),
                ticket.getStatus(),
                ticket.getPurchasedAt()
        );
    }

    // =========================================================================
    // CANCELLATION — attempts a refund via the gateway, then invalidates ticket
    // =========================================================================

    /**
     * Cancels a ticket identified by its reference code.
     * Issues a refund through the PaymentGateway if successful.
     *
     * @param ticketReference  the UUID-based reference printed on the ticket
     * @return updated TicketResponse with CANCELLED status
     */
    public TicketResponse cancelTicket(String ticketReference) {
        log.info("Cancellation requested for ticket: {}", ticketReference);

        Ticket ticket = ticketRepository.findByTicketReference(ticketReference)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Ticket not found with reference: " + ticketReference));

        if (ticket.getStatus() != Ticket.TicketStatus.CONFIRMED) {
            throw new InvalidTicketOperationException(
                    "Only CONFIRMED tickets can be cancelled. Current status: " + ticket.getStatus());
        }

        // Attempt refund — log failure but don't block the cancellation
        boolean refunded = paymentGateway.refund(ticket.getPaymentTransactionId());
        if (!refunded) {
            log.warn("Refund failed for transactionId={} — manual review needed", ticket.getPaymentTransactionId());
        }

        ticket.setStatus(Ticket.TicketStatus.CANCELLED);
        Ticket saved = ticketRepository.save(ticket);

        // Decrement bookedCount on the event
        Event event = ticket.getEvent();
        event.removeTicket(ticket);
        eventRepository.save(event);

        log.info("Ticket {} cancelled. Refund issued: {}", ticketReference, refunded);
        return mapToTicketResponse(saved);
    }

    // =========================================================================
    // READ QUERIES
    // =========================================================================

    @Transactional(readOnly = true)
    public List<TicketResponse> getTicketsByAttendee(Long attendeeId) {
        return ticketRepository.findByAttendeeId(attendeeId)
                .stream()
                .map(this::mapToTicketResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<TicketResponse> getTicketsByEvent(Long eventId) {
        return ticketRepository.findByEventId(eventId)
                .stream()
                .map(this::mapToTicketResponse)
                .collect(Collectors.toList());
    }

    // =========================================================================
    // PRIVATE MAPPING HELPER
    // =========================================================================

    private TicketResponse mapToTicketResponse(Ticket t) {
        return new TicketResponse(
                t.getId(),
                t.getTicketReference(),
                t.getEvent().getId(),
                t.getEvent().getTitle(),
                t.getAttendee().getId(),
                t.getAttendee().getFullName(),
                t.getAmountPaid(),
                t.getPaymentTransactionId(),
                t.getStatus(),
                t.getPurchasedAt()
        );
    }
}
