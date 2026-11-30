package com.beanstack.qure.audit.api.dto;

import com.beanstack.qure.audit.domain.AppointmentAuditEventType;
import com.beanstack.qure.appointment.domain.AppointmentStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record AppointmentAuditResponse(
        UUID id,
        UUID appointmentId,
        UUID actorUserId,
        AppointmentAuditEventType eventType,
        AppointmentStatus previousStatus,
        AppointmentStatus newStatus,
        String reason,
        UUID relatedAppointmentId,
        OffsetDateTime occurredAt
) {
}