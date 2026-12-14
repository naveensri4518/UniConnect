package com.uniconnect.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** A registered student. studentCode is the Student ID shown to people, for example "STU2026001". */
@Entity
@Table(name = "students")
@Getter
@Setter
@NoArgsConstructor
public class Student {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String studentCode;

    @Column(nullable = false, length = 120)
    private String fullName;

    /** Stored lower-case. Unique when present. */
    @Column(unique = true, length = 160)
    private String email;

    @Column(length = 120)
    private String program;

    @Column(name = "year_of_study")
    private Integer yearOfStudy;

    /** BCrypt hash only. Plaintext passwords are never stored. */
    @Column(length = 255)
    private String passwordHash;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
