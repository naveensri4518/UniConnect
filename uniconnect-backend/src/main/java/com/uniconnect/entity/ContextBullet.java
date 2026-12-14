package com.uniconnect.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * One short line of context about a case that a department may be shown, so the student does not have to
 * repeat their story. The student controls it. Who can read it is decided in PrivacyService, not here.
 */
@Entity
@Table(name = "context_bullets")
@Getter
@Setter
@NoArgsConstructor
public class ContextBullet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "case_id", nullable = false, foreignKey = @ForeignKey(name = "fk_context_case"))
    private StudentCase studentCase;

    /** Null means "share with every department assigned to the case". Set means "only this department". */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id", foreignKey = @ForeignKey(name = "fk_context_department"))
    private Department department;

    @Column(nullable = false, length = 300)
    private String content;

    /** When true, no department is ever shown this bullet. */
    @Column(name = "is_hidden", nullable = false)
    private boolean hidden = false;

    /** When true, only clinical departments may be shown this bullet. It can be turned on but never off. */
    @Column(name = "is_clinical", nullable = false)
    private boolean clinical = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) {
            createdAt = now;
        }
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
