package com.beanstack.qure.patient.api.dto;

import java.time.Instant;
import java.util.UUID;

import com.beanstack.qure.patient.domain.BloodGroup;

public record MedicalProfileResponse(

    UUID id,

    UUID patientProfileId,

    BloodGroup bloodGroup,

    String emergencyContactName,

    String emergencyContactPhone,

    String emergencyContactRelationship,

    Instant createdAt,

    Instant updatedAt

) {
}