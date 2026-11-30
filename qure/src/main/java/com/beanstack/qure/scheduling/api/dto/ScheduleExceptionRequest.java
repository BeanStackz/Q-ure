package com.beanstack.qure.scheduling.api.dto;

import com.beanstack.qure.scheduling.domain.ScheduleExceptionType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public record ScheduleExceptionRequest(

        @NotNull(message = "Exception date is required")
        @FutureOrPresent(message = "Exception date cannot be in the past")
        LocalDate exceptionDate,

        @NotNull(message = "Exception type is required")
        ScheduleExceptionType exceptionType,

        @Size(max = 500, message = "Reason cannot exceed 500 characters")
        String reason,

        @NotNull(message = "Sessions must be provided; use an empty array if there are none")
        @Valid
        List<ExceptionSessionRequest> sessions

) {
}