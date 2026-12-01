package com.beanstack.qure.queue.api.dto;

import com.beanstack.qure.queue.domain.QueueEntryStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record DoctorQueueEntryResponse(
        UUID id,
        UUID appointmentId,
        int queueNumber,
        QueueEntryStatus status,

        String patientName,
        String patientPhoneNumber,

        OffsetDateTime appointmentStartAt,
        OffsetDateTime appointmentEndAt,

        String reasonForVisit,

        OffsetDateTime checkedInAt,
        OffsetDateTime calledAt,
        OffsetDateTime completedAt
) {
}