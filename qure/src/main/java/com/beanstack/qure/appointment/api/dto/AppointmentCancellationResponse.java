package com.beanstack.qure.appointment.api.dto;

import com.beanstack.qure.appointment.domain.AppointmentStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record AppointmentCancellationResponse(
        UUID appointmentId,
        AppointmentStatus status,
        String cancellationReason,
        OffsetDateTime cancelledAt
) {}