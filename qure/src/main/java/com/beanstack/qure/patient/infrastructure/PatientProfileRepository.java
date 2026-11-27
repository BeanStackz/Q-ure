package com.beanstack.qure.patient.infrastructure;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.beanstack.qure.patient.domain.PatientProfile;

public interface PatientProfileRepository
        extends JpaRepository<PatientProfile, UUID> {

    Optional<PatientProfile> findByUserId(UUID userId);

    boolean existsByUserId(UUID userId);
}