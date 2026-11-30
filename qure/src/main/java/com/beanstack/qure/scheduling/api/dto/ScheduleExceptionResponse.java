package com.beanstack.qure.scheduling.api.dto;

import com.beanstack.qure.scheduling.domain.ScheduleExceptionType;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record ScheduleExceptionResponse(

        UUID id,

        LocalDate exceptionDate,

        ScheduleExceptionType exceptionType,

        String reason,

        boolean active,

        List<ExceptionSessionResponse> sessions,

        Instant createdAt,

        Instant updatedAt

) {
}