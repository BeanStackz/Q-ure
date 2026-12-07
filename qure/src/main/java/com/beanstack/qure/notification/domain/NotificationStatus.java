package com.beanstack.qure.notification.domain;

public enum NotificationStatus {
    PENDING,
    PROCESSING,
    SENT,
    RETRY_SCHEDULED,
    FAILED,
    CANCELLED
}