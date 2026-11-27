package com.beanstack.qure.patient.api.dto;

import com.beanstack.qure.patient.domain.AllergySeverity;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AllergyRequest(

    @NotBlank
    @Size(max = 150)
    String substance,

    @Size(max = 255)
    String reaction,

    @NotNull
    AllergySeverity severity,

    @Size(max = 2000)
    String notes

) {}