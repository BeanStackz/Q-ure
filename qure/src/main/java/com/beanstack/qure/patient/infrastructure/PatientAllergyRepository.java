package com.beanstack.qure.patient.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.beanstack.qure.patient.domain.PatientAllergy;

public interface PatientAllergyRepository
        extends JpaRepository<PatientAllergy, UUID> {

    List<PatientAllergy> findAllByPatientProfileIdAndActiveTrue(
            UUID patientProfileId
    );

    Optional<PatientAllergy> findByIdAndPatientProfileIdAndActiveTrue(
            UUID id,
            UUID patientProfileId
    );
}