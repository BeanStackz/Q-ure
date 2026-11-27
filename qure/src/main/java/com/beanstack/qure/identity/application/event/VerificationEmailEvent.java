package com.beanstack.qure.identity.application.event;

public record VerificationEmailEvent(
        String recipient,
        String verificationUrl
) {
}