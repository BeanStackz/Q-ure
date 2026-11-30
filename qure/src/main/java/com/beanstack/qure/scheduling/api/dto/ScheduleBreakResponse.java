package com.beanstack.qure.scheduling.api.dto;

import java.time.LocalTime;
import java.util.UUID;

public record ScheduleBreakResponse(

        UUID id,

        LocalTime startTime,

        LocalTime endTime

) {
}