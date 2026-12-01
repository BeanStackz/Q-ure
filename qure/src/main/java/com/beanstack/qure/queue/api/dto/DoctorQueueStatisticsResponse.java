package com.beanstack.qure.queue.api.dto;

public record DoctorQueueStatisticsResponse(
        long totalPatients,
        long waiting,
        long inConsultation,
        long completed,
        long skipped,
        long noShow
) {
}