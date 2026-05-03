package com.eventmgmt.repository;

import com.eventmgmt.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

// =============================================================================
//  REPOSITORY LAYER
//  Each interface extends JpaRepository to inherit standard CRUD operations.
//  Custom queries use JPQL so they remain database-agnostic.
// =============================================================================

// -----------------------------------------------------------------------------
// UserRepository — queries across the entire User hierarchy
// -----------------------------------------------------------------------------
@Repository
interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
}

// -----------------------------------------------------------------------------
// AttendeeRepository — Attendee-specific queries
// -----------------------------------------------------------------------------
@Repository
interface AttendeeRepository extends JpaRepository<Attendee, Long> {
    Optional<Attendee> findByEmail(String email);

    @Query("SELECT a FROM Attendee a WHERE a.walletBalance >= :minBalance")
    List<Attendee> findByMinimumWalletBalance(@Param("minBalance") double minBalance);
}

// -----------------------------------------------------------------------------
// OrganizerRepository — Organizer-specific queries
// -----------------------------------------------------------------------------
@Repository
interface OrganizerRepository extends JpaRepository<Organizer, Long> {
    Optional<Organizer> findByEmail(String email);
    Optional<Organizer> findByOrganizationName(String organizationName);
}

// -----------------------------------------------------------------------------
// EventRepository — Core event queries used by BookingService
// -----------------------------------------------------------------------------
@Repository
interface EventRepository extends JpaRepository<Event, Long> {

    List<Event> findByOrganizerId(Long organizerId);

    List<Event> findByCatalogId(Long catalogId);

    /**
     * Finds all events with available capacity (used by browse/search flow).
     * JPQL expression keeps the query DB-agnostic.
     */
    @Query("SELECT e FROM Event e WHERE e.bookedCount < e.totalCapacity")
    List<Event> findAvailableEvents();

    /**
     * Finds events starting within a date range.
     */
    @Query("SELECT e FROM Event e WHERE e.startDateTime BETWEEN :from AND :to")
    List<Event> findEventsBetween(
            @Param("from") LocalDateTime from,
            @Param("to")   LocalDateTime to);

    /**
     * Checks capacity in a single query — used by BookingService to validate
     * before charging the attendee.
     * Returns true when bookedCount < totalCapacity.
     */
    @Query("SELECT (e.bookedCount < e.totalCapacity) FROM Event e WHERE e.id = :eventId")
    boolean hasAvailableCapacity(@Param("eventId") Long eventId);

    /**
     * Counts how many tickets have already been booked for an event.
     * Provides an accurate count directly from DB to avoid stale in-memory state.
     */
    @Query("SELECT e.bookedCount FROM Event e WHERE e.id = :eventId")
    Optional<Integer> findBookedCountById(@Param("eventId") Long eventId);
}

// -----------------------------------------------------------------------------
// EventCatalogRepository
// -----------------------------------------------------------------------------
@Repository
interface EventCatalogRepository extends JpaRepository<EventCatalog, Long> {
    Optional<EventCatalog> findByName(String name);
}

// -----------------------------------------------------------------------------
// TicketRepository — used by BookingService to persist and retrieve tickets
// -----------------------------------------------------------------------------
@Repository
interface TicketRepository extends JpaRepository<Ticket, Long> {

    List<Ticket> findByAttendeeId(Long attendeeId);

    List<Ticket> findByEventId(Long eventId);

    Optional<Ticket> findByTicketReference(String ticketReference);

    /**
     * Counts confirmed tickets for a given event — used for capacity double-check.
     */
    @Query("SELECT COUNT(t) FROM Ticket t WHERE t.event.id = :eventId AND t.status = 'CONFIRMED'")
    long countConfirmedTicketsByEventId(@Param("eventId") Long eventId);

    boolean existsByAttendeeIdAndEventId(Long attendeeId, Long eventId);
}
