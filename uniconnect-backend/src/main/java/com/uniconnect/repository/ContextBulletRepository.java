package com.uniconnect.repository;

import com.uniconnect.entity.ContextBullet;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContextBulletRepository extends JpaRepository<ContextBullet, Long> {

    @EntityGraph(attributePaths = {"department"})
    List<ContextBullet> findByStudentCase_IdOrderByIdAsc(Long caseId);

    boolean existsByStudentCase_Id(Long caseId);
}
