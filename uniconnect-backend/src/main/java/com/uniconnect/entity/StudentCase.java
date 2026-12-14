package com.uniconnect.entity;

import com.uniconnect.enums.PriorityBadge;
import com.uniconnect.enums.ResolutionStatus;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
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
import jakarta.persistence.OrderColumn;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** A support case. Named StudentCase because "Case" is a reserved word in some SQL contexts. */
@Entity
@Table(name = "cases")
@Getter
@Setter
@NoArgsConstructor
public class StudentCase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Public id such as "UC-1001". Assigned right after the row gets its numeric id. */
    @Column(nullable = false, unique = true, length = 48)
    private String caseCode;

    /** Null while the case is anonymous. Filled when the student claims it after login. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", foreignKey = @ForeignKey(name = "fk_cases_student"))
    private Student student;

    @Column(name = "is_anonymous", nullable = false)
    private boolean anonymous = true;

    /** SHA-256 of the access token returned at creation. The raw token is never stored. */
    @Column(name = "access_token_hash", nullable = false, length = 64)
    private String accessTokenHash;

    @Column(name = "primary_need_id", length = 64)
    private String primaryNeedId;

    @Column(name = "secondary_need_id", length = 64)
    private String secondaryNeedId;

    /** A short note the owning student can add through PATCH /api/cases/{caseId}. */
    @Column(name = "student_note", length = 500)
    private String studentNote;

    /** Every card the student selected, in the order they were chosen. */
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(
            name = "case_selected_needs",
            joinColumns = @JoinColumn(name = "case_id", foreignKey = @ForeignKey(name = "fk_case_needs_case")))
    @OrderColumn(name = "position")
    @Column(name = "need_id", nullable = false, length = 64)
    private List<String> selectedNeeds = new ArrayList<>();

    // VARCHAR instead of a native MySQL ENUM, so adding or renaming values never needs an ALTER.
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "priority_badge", nullable = false, length = 20)
    private PriorityBadge priorityBadge = PriorityBadge.STANDARD_48H;

    @Column(name = "urgent_escalation", nullable = false)
    private boolean urgentEscalation = false;

    // VARCHAR instead of a native MySQL ENUM, so adding a value such as STILL_STUCK never needs an ALTER.
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "resolution_status", nullable = false, length = 20)
    private ResolutionStatus resolutionStatus = ResolutionStatus.OPEN;

    @Column(name = "escalated_to_tier2", nullable = false)
    private boolean escalatedToTier2 = false;

    /** Demo only. Set when the student skips the 24-hour wait after all appointments are completed. */
    @Column(name = "simulated_24h_elapsed", nullable = false)
    private boolean simulated24hElapsed = false;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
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
