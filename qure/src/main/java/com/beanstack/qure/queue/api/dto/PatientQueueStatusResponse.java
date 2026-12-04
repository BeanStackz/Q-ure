package com.beanstack.qure.queue.api.dto;

import com.beanstack.qure.queue.domain.QueueEntryStatus;
import com.beanstack.qure.queue.domain.QueueStatus;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public record PatientQueueStatusResponse(

        UUID appointmentId,

        LocalDate queueDate,

        Integer queueNumber,

        QueueStatus queueStatus,

        QueueEntryStatus entryStatus,

        long patientsAhead,

        Integer currentlyServingQueueNumber,

        Integer estimatedWaitMinutes,

        OffsetDateTime lastUpdatedAt

) {
}