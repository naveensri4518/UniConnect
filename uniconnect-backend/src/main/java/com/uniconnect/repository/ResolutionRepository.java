package com.uniconnect.repository;

import com.uniconnect.entity.ResolutionRecord;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ResolutionRepository extends JpaRepository<ResolutionRecord, Long> {

    boolean existsByStudentCase_Id(Long caseId);

    Optional<ResolutionRecord> findByStudentCase_Id(Long caseId);
}
