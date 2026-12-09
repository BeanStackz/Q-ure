package com.beanstack.qure.consultation.api.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PrescriptionItemRequest(

        @NotBlank
        @Size(max = 255)
        String medicineName,

        @NotBlank
        @Size(max = 100)
        String strength,

        @NotBlank
        @Size(max = 100)
        String dosage,

        @NotBlank
        @Size(max = 50)
        String route,

        @NotBlank
        @Size(max = 100)
        String frequency,

        @NotNull
        @Min(1)
        @Max(3650)
        Integer durationDays,

        @NotNull
        @Min(1)
        @Max(10000)
        Integer quantity,

        String instructions

) {}