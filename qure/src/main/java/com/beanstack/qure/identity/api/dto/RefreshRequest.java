package com.beanstack.qure.identity.api.dto;

import jakarta.validation.constraints.NotBlank;

public record RefreshRequest(

    @NotBlank
    String refreshToken
) 
{}
