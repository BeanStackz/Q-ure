package com.beanstack.qure.notification.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "clinic.email.brevo")
public record BrevoProperties(
        String apiKey,
        String senderEmail,
        String senderName,
        String baseUrl
) {
}