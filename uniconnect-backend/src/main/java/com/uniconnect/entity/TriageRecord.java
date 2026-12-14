package com.uniconnect.entity;

import com.uniconnect.enums.PriorityBadge;
import com.uniconnect.enums.SafetyResponse;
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
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** One triage assessment for a case. A case can have several if the student retakes the questions. */
@Entity
@Table(name = "triage_records")
@Getter
@Setter
@NoArgsConstructor
public class TriageRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "case_id", nullable = false, foreignKey = @ForeignKey(name = "fk_triage_case"))
    private StudentCase studentCase;

    /** JSON array of the card ids the student selected on Screen 1. */
    @Column(name = "selected_tags", nullable = false, columnDefinition = "TEXT")
    private String selectedTags;

    /** The card the student said affects them most. */
    @Column(name = "primary_card_id", nullable = false, length = 64)
    private String primaryCardId;

    /** Optional free text. May be empty. */
    @Column(name = "student_description", columnDefinition = "TEXT")
    private String studentDescription;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "safety_response", nullable = false, length = 32)
    private SafetyResponse safetyResponse;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "urgency_response", nullable = false, length = 20)
    private PriorityBadge urgencyResponse;

    /** JSON of the validated outcome: source, needs, priority, departments, explanation. */
    @Column(name = "ai_result", nullable = false, columnDefinition = "TEXT")
    private String aiResult;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
