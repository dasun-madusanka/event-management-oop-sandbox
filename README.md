# Event Management System — Spring Boot Backend

Academic research project demonstrating OOP principles (Inheritance, Composition,
Aggregation) in a production-style layered Spring Boot architecture.

---

## Project Structure

```
src/main/java/com/eventmgmt/
├── EventManagementApplication.java   ← Spring Boot entry point
│
├── entity/
│   ├── User.java                     ← Abstract base (Inheritance root)
│   ├── Attendee.java                 ← Extends User (Inheritance)
│   ├── Organizer.java                ← Extends User (Inheritance)
│   ├── Event.java                    ← Composition WHOLE + Aggregation PART
│   ├── Ticket.java                   ← Composition PART (cannot exist alone)
│   └── EventCatalog.java             ← Aggregation WHOLE
│
├── gateway/
│   ├── PaymentGateway.java           ← Interface (Dependency Inversion)
│   └── MockPaymentGateway.java       ← Concrete implementation
│
├── repository/
│   └── Repositories.java             ← All 6 JpaRepository interfaces
│
├── service/
│   ├── BookingService.java           ← Core checkout sequence (6 steps)
│   └── DomainServices.java           ← Event, Catalog, Attendee, Organizer services
│
├── controller/
│   ├── BookingController.java        ← Booking API endpoints
│   └── DomainControllers.java        ← Event, Catalog, Attendee, Organizer endpoints
│
├── dto/
│   └── Dtos.java                     ← All request/response records
│
└── exception/
    ├── DomainExceptions.java          ← ResourceNotFoundException, etc.
    └── GlobalExceptionHandler.java    ← @RestControllerAdvice
```

---

## OOP Principles Implemented

### 1. Inheritance (IS-A)

```
User (abstract)
 ├── Attendee   — adds walletBalance, bookedTickets list
 └── Organizer  — adds organizationName, managedEvents list
```

**JPA mapping:** `InheritanceType.JOINED` — each subclass has its own table sharing
the `users` parent table via a primary-key join.

**Polymorphism:** `User.getRole()` is abstract; each subclass returns its own role
string without any `instanceof` checks needed.

---

### 2. Composition (Event → Ticket)

A `Ticket` cannot exist without its parent `Event`.

**JPA enforcement:**
```java
// On Event:
@OneToMany(mappedBy = "event", cascade = CascadeType.ALL, orphanRemoval = true)
private List<Ticket> tickets;

// On Ticket:
@ManyToOne(optional = false)
@JoinColumn(name = "event_id", nullable = false)
private Event event;
```

- `cascade = CascadeType.ALL` → creating/deleting an Event cascades to its Tickets.
- `orphanRemoval = true` → removing a Ticket from the list deletes its DB row.
- `nullable = false` → the DB rejects any Ticket without a valid `event_id`.
- `EventService.deleteEvent()` calls `eventRepository.delete(event)`, which JPA
  cascades to all Tickets automatically.

---

### 3. Aggregation (EventCatalog → Event)

Deleting an `EventCatalog` leaves its `Event` rows intact.

**JPA enforcement:**
```java
// On EventCatalog — no CascadeType.REMOVE, no orphanRemoval:
@OneToMany(mappedBy = "catalog",
           cascade = {CascadeType.PERSIST, CascadeType.MERGE})
private List<Event> events;

// On Event — nullable FK:
@ManyToOne
@JoinColumn(name = "catalog_id", nullable = true)
private EventCatalog catalog;

// Lifecycle hook on EventCatalog:
@PreRemove
private void detachEventsBeforeDelete() {
    for (Event e : events) { e.setCatalog(null); }
    events.clear();
}
```

`@PreRemove` fires before JPA issues the DELETE, setting all `catalog_id` FKs to
NULL so the Event rows survive.

---

### 4. Layered Architecture

```
HTTP Request
    │
    ▼
Controller          ← validates input, delegates, serialises response
    │
    ▼
Service             ← all business logic, @Transactional, calls gateway
    │         │
    ▼         ▼
Repository  PaymentGateway  ← Spring Data JPA / interface abstraction
    │
    ▼
Database (H2 / PostgreSQL)
```

---

## The Booking Checkout Sequence (BookingService.purchaseTicket)

```
Attendee → POST /api/bookings
              │
              ▼
         BookingController.purchaseTicket(BookingRequest)
              │
              ▼ delegates
         BookingService.purchaseTicket(BookingRequest)
              │
              ├─ 1. attendeeRepository.findById()       → 404 if missing
              ├─ 2. eventRepository.findById()           → 404 if missing
              ├─ 3. eventRepository.hasAvailableCapacity() → 409 if full
              ├─ 4. paymentGateway.charge()              → 402 if declined
              ├─ 5. event.addTicket(ticket)              → Composition invariant
              │     eventRepository.save(event)          → cascades Ticket insert
              └─ 6. return BookingConfirmation DTO
```

---

## Running the Project

```bash
# Build and run (H2 in-memory DB, no setup needed)
mvn spring-boot:run

# Run tests
mvn test

# H2 Console (inspect DB at runtime)
open http://localhost:8080/h2-console
# JDBC URL: jdbc:h2:mem:eventdb
```

---

## Sample API Calls

```bash
# 1. Register an Attendee
curl -X POST http://localhost:8080/api/attendees \
  -H "Content-Type: application/json" \
  -d '{"fullName":"Alice","email":"alice@example.com","passwordHash":"hash","phone":"0771234567","walletBalance":500.0}'

# 2. Register an Organizer
curl -X POST http://localhost:8080/api/organizers \
  -H "Content-Type: application/json" \
  -d '{"fullName":"Bob","email":"bob@corp.com","passwordHash":"hash","phone":"0777654321","organizationName":"Corp Events","bankAccountNumber":"001-1234"}'

# 3. Create an Event
curl -X POST http://localhost:8080/api/events \
  -H "Content-Type: application/json" \
  -d '{"title":"Tech Summit","description":"Annual tech conference","venue":"Colombo Hilton","startDateTime":"2026-09-01T09:00:00","endDateTime":"2026-09-01T18:00:00","totalCapacity":200,"ticketPrice":150.0,"organizerId":1}'

# 4. Purchase a Ticket (the core checkout sequence)
curl -X POST http://localhost:8080/api/bookings \
  -H "Content-Type: application/json" \
  -d '{"attendeeId":1,"eventId":1}'

# 5. Cancel a Ticket
curl -X DELETE http://localhost:8080/api/bookings/TKT-XXXXXXXX

# 6. Delete a Catalog (Aggregation — events survive)
curl -X DELETE http://localhost:8080/api/catalogs/1

# 7. Delete an Event (Composition — tickets are destroyed)
curl -X DELETE http://localhost:8080/api/events/1
```

---

## PlantUML Diagram

The file `EventManagementSystem.puml` contains the complete class diagram.
Generate it with:

```bash
# Using the PlantUML JAR
java -jar plantuml.jar EventManagementSystem.puml

# Or online: paste the .puml content into https://www.plantuml.com/plantuml
```

Key relationships shown in the diagram:
- **Filled diamond** `*-->` = Composition (Event → Ticket)
- **Open diamond** `o-->` = Aggregation (EventCatalog → Event)
- **Hollow arrow** `<|--` = Inheritance (Attendee/Organizer ← User)
- **Dashed arrow** `..|>` = Interface implementation (MockPaymentGateway → PaymentGateway)

---

## Dependencies

| Dependency | Purpose |
|---|---|
| `spring-boot-starter-web` | REST controllers, Jackson, embedded Tomcat |
| `spring-boot-starter-data-jpa` | Repositories, Hibernate ORM |
| `spring-boot-starter-validation` | @Valid, @NotNull, @Email, etc. |
| `h2` | In-memory database (swap for PostgreSQL in prod) |
| `lombok` | @Getter/@Setter/@NoArgsConstructor |
| `spring-boot-starter-test` | JUnit 5, Mockito |
