package com.beanstack.qure.appointment.api.dto;

import jakarta.validation.constraints.NotNull;
import java.time.OffsetDateTime;

public record AppointmentRescheduleRequest(

        @NotNull(message = "New appointment start time is required")
        OffsetDateTime newStartAt

) {}