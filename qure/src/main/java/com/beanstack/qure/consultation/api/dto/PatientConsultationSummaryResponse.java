package com.beanstack.qure.consultation.api.dto;

import com.beanstack.qure.consultation.domain.ConsultationStatus;

import java.time.Instant;
import java.util.UUID;

public record PatientConsultationSummaryResponse(
        UUID consultationId,
        UUID appointmentId,
        String doctorName,
        String doctorSpecialization,
        ConsultationStatus status,
        Instant startedAt,
        Instant completedAt
) {
}