package com.beanstack.qure.patient.api.dto;

import java.time.Instant;
import java.util.UUID;

public record PatientHistoryAccessGrantResponse(
        UUID id,
        UUID doctorProfileId,
        String doctorName,
        String specialization,
        String consentVersion,
        Instant grantedAt,
        Instant revokedAt,
        boolean active
) {}