package com.beanstack.qure.doctor.api.dto;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public record DoctorAvailableSlotResponse(
        UUID doctorProfileId,
        LocalDate date,
        OffsetDateTime startAt,
        OffsetDateTime endAt,
        Integer durationMinutes
) {
}