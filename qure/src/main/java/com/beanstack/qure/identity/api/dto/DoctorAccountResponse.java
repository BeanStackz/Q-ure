package com.beanstack.qure.identity.api.dto;

import java.util.UUID;

public record DoctorAccountResponse(
        UUID userId,
        String email,
        String role,
        String temporaryPassword,
        boolean mustChangePassword
) {}