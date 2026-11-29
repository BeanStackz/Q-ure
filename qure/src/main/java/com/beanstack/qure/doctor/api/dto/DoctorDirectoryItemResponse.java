package com.beanstack.qure.doctor.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record DoctorDirectoryItemResponse(
    UUID id,
    String displayName,
    String specialization,
    String qualifications,
    Integer experienceYears,
    String bio,
    String department,
    BigDecimal consultationFee,
    String clinicAddress
) {}