package com.uniconnect.repository;

import com.uniconnect.entity.Student;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudentRepository extends JpaRepository<Student, Long> {

    Optional<Student> findByStudentCode(String studentCode);

    Optional<Student> findByStudentCodeIgnoreCase(String studentCode);

    Optional<Student> findByEmailIgnoreCase(String email);

    boolean existsByStudentCodeIgnoreCase(String studentCode);

    boolean existsByEmailIgnoreCase(String email);
}
