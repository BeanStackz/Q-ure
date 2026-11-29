package com.beanstack.qure.doctor.api.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record DoctorProfileRequest(

    @NotBlank
    @Size(max = 150)
    String displayName,

    @NotBlank
    @Size(max = 150)
    String specialization,

    @NotBlank
    @Size(max = 500)
    String qualifications,

    @NotNull
    @Min(0)
    Integer experienceYears,

    @Size(max = 5000)
    String bio,

    @Size(max = 150)
    String department,

    @NotNull
    @DecimalMin("0.00")
    BigDecimal consultationFee,

    @Size(max = 5000)
    String clinicAddress

) {}