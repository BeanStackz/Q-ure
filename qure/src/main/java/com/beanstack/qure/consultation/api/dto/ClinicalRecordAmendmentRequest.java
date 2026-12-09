package com.beanstack.qure.consultation.api.dto;

import com.beanstack.qure.consultation.domain.ClinicalAmendmentTargetType;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record ClinicalRecordAmendmentRequest(

        @NotNull
        ClinicalAmendmentTargetType targetType,

        @NotNull
        UUID targetRecordId,

        @NotBlank
        @Size(max = 5000)
        String amendmentText,

        @NotBlank
        @Size(max = 1000)
        String reason

) {
}