package com.beanstack.qure.consultation.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ConsultationVitalsResponse(

        UUID id,
        UUID consultationId,
        UUID recordedByUserId,

        Integer systolicBp,
        Integer diastolicBp,
        Integer heartRate,

        BigDecimal temperatureCelsius,
        Integer respiratoryRate,
        BigDecimal oxygenSaturation,

        BigDecimal heightCm,
        BigDecimal weightKg,
        BigDecimal bmi,

        Instant recordedAt,
        Instant createdAt,
        Instant updatedAt

) {}