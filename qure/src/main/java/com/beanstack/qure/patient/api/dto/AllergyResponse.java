package com.beanstack.qure.patient.api.dto;

import java.time.Instant;
import java.util.UUID;

import com.beanstack.qure.patient.domain.AllergySeverity;

public record AllergyResponse(
    UUID id,
    String substance,
    String reaction,
    AllergySeverity severity,
    String notes,
    Instant createdAt,
    Instant updatedAt
) {}