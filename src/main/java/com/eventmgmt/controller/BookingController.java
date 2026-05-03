package com.eventmgmt.controller;

import com.eventmgmt.dto.BookingConfirmation;
import com.eventmgmt.dto.BookingRequest;
import com.eventmgmt.dto.TicketResponse;
import com.eventmgmt.service.BookingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller for the ticket-purchase (booking) flow.
 *
 * Architectural role: CONTROLLER LAYER — receives HTTP requests, delegates
 * ALL business logic to BookingService, and serialises the result as JSON.
 *
 * The controller knows nothing about repositories, payment gateways, or JPA.
 * It only knows about DTOs and its single service dependency.
 *
 * Endpoints:
 *  POST   /api/bookings              — purchase a ticket (the core checkout sequence)
 *  DELETE /api/bookings/{reference}  — cancel a ticket by reference code
 *  GET    /api/bookings/attendee/{id}— list all tickets for an attendee
 *  GET    /api/bookings/event/{id}   — list all tickets for an event
 */
@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    /**
     * THE CORE CHECKOUT ENDPOINT.
     *
     * Accepts a booking request and synchronously:
     *   1. Validates attendee + event existence.
     *   2. Checks capacity.
     *   3. Charges via PaymentGateway.
     *   4. Persists the Ticket.
     *   5. Returns a BookingConfirmation.
     *
     * On failure the GlobalExceptionHandler converts domain exceptions
     * to the appropriate HTTP status codes (409, 402, 404, etc.).
     */
    @PostMapping
    public ResponseEntity<BookingConfirmation> purchaseTicket(
            @Valid @RequestBody BookingRequest request) {

        BookingConfirmation confirmation = bookingService.purchaseTicket(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(confirmation);
    }

    /**
     * Cancel a ticket by its reference code (e.g. "TKT-A1B2C3D4").
     * Triggers a refund via the PaymentGateway.
     */
    @DeleteMapping("/{ticketReference}")
    public ResponseEntity<TicketResponse> cancelTicket(
            @PathVariable String ticketReference) {

        TicketResponse cancelled = bookingService.cancelTicket(ticketReference);
        return ResponseEntity.ok(cancelled);
    }

    /** Get all tickets purchased by a specific Attendee. */
    @GetMapping("/attendee/{attendeeId}")
    public ResponseEntity<List<TicketResponse>> getTicketsByAttendee(
            @PathVariable Long attendeeId) {

        return ResponseEntity.ok(bookingService.getTicketsByAttendee(attendeeId));
    }

    /** Get all tickets issued for a specific Event. */
    @GetMapping("/event/{eventId}")
    public ResponseEntity<List<TicketResponse>> getTicketsByEvent(
            @PathVariable Long eventId) {

        return ResponseEntity.ok(bookingService.getTicketsByEvent(eventId));
    }
}
