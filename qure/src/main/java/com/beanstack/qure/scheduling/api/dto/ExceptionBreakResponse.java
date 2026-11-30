package com.beanstack.qure.scheduling.api.dto;

import java.time.LocalTime;
import java.util.UUID;

public record ExceptionBreakResponse(

        UUID id,

        LocalTime startTime,

        LocalTime endTime

) {
}