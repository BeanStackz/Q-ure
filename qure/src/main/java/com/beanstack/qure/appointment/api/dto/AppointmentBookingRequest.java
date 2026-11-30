package com.beanstack.qure.appointment.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;
import java.util.UUID;

public record AppointmentBookingRequest(

        @NotNull
        UUID doctorProfileId,

        @NotNull
        OffsetDateTime startAt,

        @Size(max = 1000)
        String reasonForVisit,

        @Size(max = 5000)
        String patientNotes
) {
}