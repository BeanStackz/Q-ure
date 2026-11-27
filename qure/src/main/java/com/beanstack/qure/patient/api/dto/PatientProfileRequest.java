package com.beanstack.qure.patient.api.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import com.beanstack.qure.patient.domain.Gender;

public record PatientProfileRequest(

    @NotBlank
    @Size(max = 100)
    String firstName,

    @NotBlank
    @Size(max = 100)
    String lastName,

    @Past
    LocalDate dateOfBirth,

    Gender gender,

    @Pattern(regexp = "^(\\+?[0-9][0-9() .-]{6,19})?$")
    String phoneNumber,

    @Size(max = 255)
    String addressLine,

    @Size(max = 100)
    String city,

    @Size(max = 100)
    String state,

    @Size(max = 15)
    String postalCode

) {
}