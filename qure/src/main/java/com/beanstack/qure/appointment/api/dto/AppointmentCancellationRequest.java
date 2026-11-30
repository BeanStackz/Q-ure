package com.beanstack.qure.appointment.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AppointmentCancellationRequest(

        @NotBlank(message = "Cancellation reason is required")
        @Size(max = 500, message = "Cancellation reason cannot exceed 500 characters")
        String reason

) {}