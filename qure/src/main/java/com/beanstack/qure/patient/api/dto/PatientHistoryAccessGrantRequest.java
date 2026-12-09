package com.beanstack.qure.patient.api.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;

public record PatientHistoryAccessGrantRequest(
        @NotNull UUID doctorProfileId,
        @NotNull Boolean accepted
) {}