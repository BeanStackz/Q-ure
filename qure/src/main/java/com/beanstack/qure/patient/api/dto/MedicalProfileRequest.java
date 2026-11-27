package com.beanstack.qure.patient.api.dto;

import com.beanstack.qure.patient.domain.BloodGroup;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record MedicalProfileRequest(

    BloodGroup bloodGroup,

    @Size(max = 150)
    String emergencyContactName,

    @Pattern(regexp = "^(\\+?[0-9][0-9() .-]{6,19})?$")
    String emergencyContactPhone,

    @Size(max = 50)
    String emergencyContactRelationship

) {
}