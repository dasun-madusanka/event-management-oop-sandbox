package com.eventmgmt.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Base class for all user types in the system.
 * Uses JPA JOINED inheritance strategy so each subclass has its own table
 * while sharing the common 'users' table — a clean OOP Inheritance mapping.
 *
 * OOP Role: ROOT of the Inheritance hierarchy (User → Attendee, User → Organizer)
 */
@Entity
@Table(name = "users")
@Inheritance(strategy = InheritanceType.JOINED)
@DiscriminatorColumn(name = "user_type", discriminatorType = DiscriminatorType.STRING)
@Getter
@Setter
@NoArgsConstructor
public abstract class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String fullName;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    @Column(nullable = false)
    private String phone;

    protected User(String fullName, String email, String passwordHash, String phone) {
        this.fullName     = fullName;
        this.email        = email;
        this.passwordHash = passwordHash;
        this.phone        = phone;
    }

    /**
     * Template method — each concrete subtype declares its role.
     * Keeps role-checking polymorphic without casting.
     */
    public abstract String getRole();
}
