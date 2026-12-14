package com.uniconnect.security;

import com.uniconnect.repository.StudentRepository;
import java.util.Locale;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Looks a student up by Student ID or email for password login.
 * Having this bean also stops Spring Boot from creating its default user and printing a random
 * password in the startup log.
 */
@Service
public class StudentUserDetailsService implements UserDetailsService {

    private final StudentRepository studentRepository;

    public StudentUserDetailsService(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String identifier) throws UsernameNotFoundException {
        String value = identifier == null ? "" : identifier.trim();
        return studentRepository.findByStudentCodeIgnoreCase(value)
                .or(() -> studentRepository.findByEmailIgnoreCase(value.toLowerCase(Locale.ROOT)))
                .filter(student -> student.getPasswordHash() != null)
                .map(student -> User.withUsername(student.getStudentCode())
                        .password(student.getPasswordHash())
                        .roles("STUDENT")
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException("No such student"));
    }
}
