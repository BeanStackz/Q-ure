package com.beanstack.qure.appointment.api.dto;

import com.beanstack.qure.appointment.domain.AppointmentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.UUID;

public record AppointmentResponse(
        UUID id,
        UUID patientProfileId,
        UUID doctorProfileId,
        OffsetDateTime startAt,
        OffsetDateTime endAt,
        AppointmentStatus status,
        BigDecimal consultationFee,
        String reasonForVisit,
        String patientNotes,
        LocalDateTime  createdAt
) {
}