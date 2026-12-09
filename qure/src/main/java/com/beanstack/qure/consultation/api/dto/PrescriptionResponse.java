package com.beanstack.qure.consultation.api.dto;

import com.beanstack.qure.consultation.domain.PrescriptionStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record PrescriptionResponse(

        UUID id,
        UUID consultationId,
        UUID prescribedByUserId,

        PrescriptionStatus status,

        Instant createdAt,
        Instant updatedAt,
        Instant finalizedAt,

        List<PrescriptionItemResponse> items

) {}