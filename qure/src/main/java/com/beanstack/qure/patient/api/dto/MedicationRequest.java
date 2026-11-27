package com.beanstack.qure.patient.api.dto;

import java.time.LocalDate;

import com.beanstack.qure.patient.domain.MedicationStatus;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

public record MedicationRequest(

    @NotBlank
    @Size(max = 150)
    String medicationName,

    @NotBlank
    @Size(max = 100)
    String dosage,

    @NotBlank
    @Size(max = 100)
    String frequency,

    @Size(max = 50)
    String route,

    @NotNull
    @PastOrPresent
    LocalDate startDate,

    LocalDate endDate,

    @NotNull
    MedicationStatus status,

    @Size(max = 2000)
    String notes

) {}