package com.uniconnect.repository;

import com.uniconnect.entity.Appointment;
import com.uniconnect.enums.AppointmentStatus;
import com.uniconnect.enums.NeedRole;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    /** True when the slot is already held by a RESERVED or CONFIRMED appointment. */
    boolean existsBySlot_IdAndStatusIn(Long slotId, Collection<AppointmentStatus> statuses);

    /** True when the case already holds an appointment for this role. */
    boolean existsByStudentCase_IdAndNeedRoleAndStatusIn(Long caseId, NeedRole needRole,
                                                         Collection<AppointmentStatus> statuses);

    @EntityGraph(attributePaths = {"department", "slot"})
    List<Appointment> findByStudentCase_IdOrderByIdAsc(Long caseId);

    /** Loads one appointment and locks its row until the transaction ends. Used when changing its status. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Appointment a where a.id = :id")
    Optional<Appointment> findByIdForUpdate(@Param("id") Long id);
}
