package com.uniconnect.repository;

import com.uniconnect.entity.StudentCase;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CaseRepository extends JpaRepository<StudentCase, Long> {

    Optional<StudentCase> findByCaseCode(String caseCode);

    /** A student's cases, newest first. */
    List<StudentCase> findByStudent_IdOrderByIdDesc(Long studentId);

    /** Locks the case row until the transaction ends, so two requests for one case run one after the other. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from StudentCase c where c.caseCode = :code")
    Optional<StudentCase> findByCaseCodeForUpdate(@Param("code") String code);
}
