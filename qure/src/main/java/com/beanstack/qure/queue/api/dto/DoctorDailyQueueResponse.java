package com.beanstack.qure.queue.api.dto;

import com.beanstack.qure.queue.domain.QueueStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record DoctorDailyQueueResponse(
        UUID queueId,
        UUID doctorProfileId,
        LocalDate queueDate,
        QueueStatus status,
        int lastQueueNumber,
        DoctorQueueStatisticsResponse statistics,
        List<DoctorQueueEntryResponse> entries
) {
}