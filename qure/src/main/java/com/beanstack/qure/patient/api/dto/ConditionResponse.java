package com.beanstack.qure.patient.api.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import com.beanstack.qure.patient.domain.ConditionStatus;

public record ConditionResponse(
    UUID id,
    String conditionName,
    LocalDate diagnosisDate,
    ConditionStatus status,
    String notes,
    Instant createdAt,
    Instant updatedAt
) {}