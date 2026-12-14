package com.uniconnect.repository;

import com.uniconnect.entity.TriageRecord;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TriageRecordRepository extends JpaRepository<TriageRecord, Long> {

    long countByStudentCase_Id(Long caseId);

    Optional<TriageRecord> findFirstByStudentCase_IdOrderByIdDesc(Long caseId);
}
