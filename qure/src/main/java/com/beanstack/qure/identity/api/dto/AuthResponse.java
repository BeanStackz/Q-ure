package com.beanstack.qure.identity.api.dto;

import java.util.UUID;

public record AuthResponse(

    UUID userId,
    String email,
    String role,
    String accessToken,
    String refreshToken,
    String tokenType,
    long expiresIn
) {
    
}
