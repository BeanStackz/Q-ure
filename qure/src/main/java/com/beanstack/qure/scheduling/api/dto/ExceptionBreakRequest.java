package com.beanstack.qure.scheduling.api.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalTime;

public record ExceptionBreakRequest(

        @NotNull(message = "Break start time is required")
        LocalTime startTime,

        @NotNull(message = "Break end time is required")
        LocalTime endTime

) {
}