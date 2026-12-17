package com.esms.settings;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SecurityLoginAttemptRepository
        extends JpaRepository<SecurityLoginAttempt, Long> {

    Optional<SecurityLoginAttempt> findByEmailIgnoreCase(String email);
}