package com.beanstack.qure.notification.provider;

public record EmailMessage(
        String recipient,
        String subject,
        String htmlContent,
        String textContent
) {
}