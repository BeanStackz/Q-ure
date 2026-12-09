package com.beanstack.qure.consultation.api.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import java.math.BigDecimal;

public record ConsultationVitalsRequest(

        @Min(40)
        @Max(300)
        Integer systolicBp,

        @Min(20)
        @Max(200)
        Integer diastolicBp,

        @Min(20)
        @Max(300)
        Integer heartRate,

        @DecimalMin("25.00")
        @DecimalMax("45.00")
        BigDecimal temperatureCelsius,

        @Min(1)
        @Max(100)
        Integer respiratoryRate,

        @DecimalMin("0.00")
        @DecimalMax("100.00")
        BigDecimal oxygenSaturation,

        @DecimalMin("20.00")
        @DecimalMax("250.00")
        BigDecimal heightCm,

        @DecimalMin("0.20")
        @DecimalMax("500.00")
        BigDecimal weightKg

) {}