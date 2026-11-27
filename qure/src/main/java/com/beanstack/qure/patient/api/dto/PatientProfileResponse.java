package com.beanstack.qure.patient.api.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import com.beanstack.qure.patient.domain.Gender;

public record PatientProfileResponse(

    UUID id,

    UUID userId,

    String firstName,

    String lastName,

    LocalDate dateOfBirth,

    Gender gender,

    String phoneNumber,

    String addressLine,

    String city,

    String state,

    String postalCode,

    Instant createdAt,

    Instant updatedAt

) {
}