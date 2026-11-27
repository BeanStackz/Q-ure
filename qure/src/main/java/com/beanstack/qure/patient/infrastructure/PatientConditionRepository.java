package com.beanstack.qure.patient.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.beanstack.qure.patient.domain.PatientCondition;

public interface PatientConditionRepository
        extends JpaRepository<PatientCondition, UUID> {

    List<PatientCondition> findAllByPatientProfileIdAndActiveTrue(
            UUID patientProfileId
    );

    Optional<PatientCondition> findByIdAndPatientProfileIdAndActiveTrue(
            UUID id,
            UUID patientProfileId
    );
}