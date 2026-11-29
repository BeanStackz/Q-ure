package com.beanstack.qure.doctor.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.beanstack.qure.doctor.domain.DoctorProfileStatus;

public record DoctorProfileResponse(
    UUID id,
    UUID userId,
    String displayName,
    String specialization,
    String qualifications,
    Integer experienceYears,
    String bio,
    String department,
    BigDecimal consultationFee,
    String clinicAddress,
    DoctorProfileStatus profileStatus,
    Instant createdAt,
    Instant updatedAt
) {}