package com.beanstack.qure.patient.infrastructure;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.beanstack.qure.patient.domain.MedicalProfile;

public interface MedicalProfileRepository
        extends JpaRepository<MedicalProfile, UUID> {

    Optional<MedicalProfile> findByPatientProfileId(UUID patientProfileId);
}