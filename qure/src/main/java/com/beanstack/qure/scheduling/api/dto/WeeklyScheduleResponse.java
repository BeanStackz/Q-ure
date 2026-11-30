package com.beanstack.qure.scheduling.api.dto;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

public record WeeklyScheduleResponse(

        UUID id,

        DayOfWeek dayOfWeek,

        LocalTime startTime,

        LocalTime endTime,

        Integer slotDurationMinutes,

        Integer bufferMinutes,

        boolean active,

        List<ScheduleBreakResponse> breaks,

        Instant createdAt,

        Instant updatedAt

) {
}