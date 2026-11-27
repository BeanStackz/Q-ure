package com.beanstack.qure.patient.api.dto;

import java.time.LocalDate;

import com.beanstack.qure.patient.domain.ConditionStatus;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

public record ConditionRequest(

    @NotBlank
    @Size(max = 150)
    String conditionName,

    @PastOrPresent
    LocalDate diagnosisDate,

    @NotNull
    ConditionStatus status,

    @Size(max = 2000)
    String notes

) {}