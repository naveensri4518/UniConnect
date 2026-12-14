package com.uniconnect.repository;

import com.uniconnect.entity.AppointmentSlot;
import com.uniconnect.entity.Department;
import com.uniconnect.enums.SlotStatus;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AppointmentSlotRepository extends JpaRepository<AppointmentSlot, Long> {

    long countByDepartment(Department department);

    List<AppointmentSlot> findByDepartmentAndStatusOrderByStartsAtAsc(Department department, SlotStatus status);

    /** Open slots that start after the given moment, earliest first. */
    List<AppointmentSlot> findByDepartmentAndStatusAndStartsAtAfterOrderByStartsAtAsc(
            Department department, SlotStatus status, LocalDateTime after);

    List<AppointmentSlot> findByDepartmentAndStartsAtBetween(Department department, LocalDateTime from, LocalDateTime to);

    /**
     * Locks the rows (SELECT ... FOR UPDATE) in id order until the transaction ends.
     * Always lock in the same order so two requests that want the same slots cannot deadlock.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from AppointmentSlot s where s.id in :ids order by s.id")
    List<AppointmentSlot> lockAllByIdIn(@Param("ids") Collection<Long> ids);
}
