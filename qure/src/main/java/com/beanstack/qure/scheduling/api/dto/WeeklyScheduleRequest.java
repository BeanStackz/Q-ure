package com.beanstack.qure.scheduling.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

public record WeeklyScheduleRequest(

        @NotNull(message = "Day of week is required")
        DayOfWeek dayOfWeek,

        @NotNull(message = "Start time is required")
        LocalTime startTime,

        @NotNull(message = "End time is required")
        LocalTime endTime,

        @NotNull(message = "Slot duration is required")
        @Min(value = 5, message = "Slot duration must be at least 5 minutes")
        @Max(value = 240, message = "Slot duration cannot exceed 240 minutes")
        Integer slotDurationMinutes,

        @NotNull(message = "Buffer duration is required")
        @Min(value = 0, message = "Buffer duration cannot be negative")
        @Max(value = 60, message = "Buffer duration cannot exceed 60 minutes")
        Integer bufferMinutes,

        @NotNull(message = "Breaks must be provided; use an empty array if there are none")
        @Valid
        List<ScheduleBreakRequest> breaks

) {
}