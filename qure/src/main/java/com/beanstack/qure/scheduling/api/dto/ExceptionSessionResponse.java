package com.beanstack.qure.scheduling.api.dto;

import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

public record ExceptionSessionResponse(

        UUID id,

        LocalTime startTime,

        LocalTime endTime,

        Integer slotDurationMinutes,

        Integer bufferMinutes,

        List<ExceptionBreakResponse> breaks

) {
}