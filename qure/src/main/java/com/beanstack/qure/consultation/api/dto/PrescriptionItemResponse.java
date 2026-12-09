package com.beanstack.qure.consultation.api.dto;

import java.time.Instant;
import java.util.UUID;

public record PrescriptionItemResponse(

        UUID id,
        UUID prescriptionId,

        String medicineName,
        String strength,
        String dosage,
        String route,
        String frequency,

        Integer durationDays,
        Integer quantity,

        String instructions,

        Instant createdAt,
        Instant updatedAt

) {}