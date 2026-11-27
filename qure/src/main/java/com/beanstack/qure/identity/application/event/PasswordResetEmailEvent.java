package com.beanstack.qure.identity.application.event;

public record PasswordResetEmailEvent(
        String recipient,
        String resetUrl
) {
}