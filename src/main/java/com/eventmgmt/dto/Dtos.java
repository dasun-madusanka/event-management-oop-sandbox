package com.eventmgmt.dto;

import com.eventmgmt.entity.Ticket;
import jakarta.validation.constraints.*;

import java.time.LocalDateTime;
import java.util.List;

// =============================================================================
//  DATA TRANSFER OBJECTS (DTOs)
//  Separate from entities to decouple the API surface from the persistence model.
//  Uses Java Records for immutability (Java 16+).
// =============================================================================

// -----------------------------------------------------------------------------
// Booking
// -----------------------------------------------------------------------------

/** Request body submitted by an Attendee to purchase a ticket. */
public record BookingRequest(
        @NotNull(message = "attendeeId is required")
        Long attendeeId,

        @NotNull(message = "eventId is required")
        Long eventId
) {}

/** Confirmation payload returned to the Attendee after a successful booking. */
public record BookingConfirmation(
        String ticketReference,
        Long ticketId,
        String eventTitle,
        String eventVenue,
        LocalDateTime eventStartDateTime,
        double amountPaid,
        String paymentTransactionId,
        Ticket.TicketStatus status,
        LocalDateTime purchasedAt
) {}

// -----------------------------------------------------------------------------
// Event
// -----------------------------------------------------------------------------

/** Payload to create or update an Event. */
public record EventRequest(
        @NotBlank(message = "title is required")
        String title,

        String description,

        @NotBlank(message = "venue is required")
        String venue,

        @NotNull(message = "startDateTime is required")
        @Future(message = "startDateTime must be in the future")
        LocalDateTime startDateTime,

        @NotNull(message = "endDateTime is required")
        LocalDateTime endDateTime,

        @Positive(message = "totalCapacity must be positive")
        int totalCapacity,

        @PositiveOrZero(message = "ticketPrice must be >= 0")
        double ticketPrice,

        Long organizerId,
        Long catalogId
) {}

/** Read-only view of an Event returned by the API. */
public record EventResponse(
        Long id,
        String title,
        String description,
        String venue,
        LocalDateTime startDateTime,
        LocalDateTime endDateTime,
        int totalCapacity,
        int bookedCount,
        int availableSeats,
        double ticketPrice,
        Long organizerId,
        Long catalogId
) {}

// -----------------------------------------------------------------------------
// EventCatalog
// -----------------------------------------------------------------------------

public record EventCatalogRequest(
        @NotBlank(message = "name is required")
        String name,

        String description
) {}

public record EventCatalogResponse(
        Long id,
        String name,
        String description,
        List<Long> eventIds
) {}

// -----------------------------------------------------------------------------
// Attendee
// -----------------------------------------------------------------------------

public record AttendeeRequest(
        @NotBlank String fullName,
        @Email    String email,
        @NotBlank String passwordHash,
        @NotBlank String phone,
        @PositiveOrZero double walletBalance
) {}

public record AttendeeResponse(
        Long id,
        String fullName,
        String email,
        String phone,
        double walletBalance,
        String role
) {}

// -----------------------------------------------------------------------------
// Organizer
// -----------------------------------------------------------------------------

public record OrganizerRequest(
        @NotBlank String fullName,
        @Email    String email,
        @NotBlank String passwordHash,
        @NotBlank String phone,
        @NotBlank String organizationName,
        @NotBlank String bankAccountNumber
) {}

public record OrganizerResponse(
        Long id,
        String fullName,
        String email,
        String phone,
        String organizationName,
        String role
) {}

// -----------------------------------------------------------------------------
// Ticket
// -----------------------------------------------------------------------------

public record TicketResponse(
        Long id,
        String ticketReference,
        Long eventId,
        String eventTitle,
        Long attendeeId,
        String attendeeName,
        double amountPaid,
        String paymentTransactionId,
        Ticket.TicketStatus status,
        LocalDateTime purchasedAt
) {}
