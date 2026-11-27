package com.beanstack.qure.patient.api.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import com.beanstack.qure.patient.domain.MedicationStatus;

public record MedicationResponse(
    UUID id,
    String medicationName,
    String dosage,
    String frequency,
    String route,
    LocalDate startDate,
    LocalDate endDate,
    MedicationStatus status,
    String notes,
    Instant createdAt,
    Instant updatedAt
) {}