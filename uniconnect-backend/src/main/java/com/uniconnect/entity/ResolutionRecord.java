package com.uniconnect.entity;

import com.uniconnect.enums.ResolutionOutcome;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** The one post-appointment check-in a case gets. The unique constraint on case_id enforces "one per case" in the database. */
@Entity
@Table(name = "resolution_records",
        uniqueConstraints = @UniqueConstraint(name = "uk_resolution_case", columnNames = "case_id"))
@Getter
@Setter
@NoArgsConstructor
public class ResolutionRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "case_id", nullable = false, foreignKey = @ForeignKey(name = "fk_resolution_case"))
    private StudentCase studentCase;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "resolution_status", nullable = false, length = 20)
    private ResolutionOutcome resolutionStatus;

    @Column(name = "student_feedback", length = 1000)
    private String studentFeedback;

    @Column(name = "escalated_to_tier2", nullable = false)
    private boolean escalatedToTier2;

    @Column(name = "submitted_at", nullable = false, updatable = false)
    private LocalDateTime submittedAt;

    @PrePersist
    void onCreate() {
        if (submittedAt == null) {
            submittedAt = LocalDateTime.now();
        }
    }
}
