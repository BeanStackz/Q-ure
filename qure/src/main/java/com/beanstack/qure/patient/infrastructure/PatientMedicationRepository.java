package com.beanstack.qure.patient.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.beanstack.qure.patient.domain.PatientMedication;

public interface PatientMedicationRepository
        extends JpaRepository<PatientMedication, UUID> {

    List<PatientMedication> findAllByPatientProfileIdAndActiveTrue(
            UUID patientProfileId
    );

    Optional<PatientMedication> findByIdAndPatientProfileIdAndActiveTrue(
            UUID id,
            UUID patientProfileId
    );
}