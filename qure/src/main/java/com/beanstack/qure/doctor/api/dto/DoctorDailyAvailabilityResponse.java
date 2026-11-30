package com.beanstack.qure.doctor.api.dto;

import java.time.LocalDate;
import java.util.List;

public record DoctorDailyAvailabilityResponse(
        LocalDate date,
        boolean available,
        int totalSlots,
        List<DoctorAvailableSlotResponse> slots
) {
}