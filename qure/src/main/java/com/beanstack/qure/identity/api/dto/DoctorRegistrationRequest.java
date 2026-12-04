package com.beanstack.qure.identity.api.dto;

import com.beanstack.qure.doctor.api.dto.DoctorProfileRequest;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record DoctorRegistrationRequest(

        @NotBlank
        @Email
        String email,

        @NotBlank
        @Size(min = 8, max = 72)
        String password,

        @NotNull
        @Valid
        DoctorProfileRequest profile

) {
}
