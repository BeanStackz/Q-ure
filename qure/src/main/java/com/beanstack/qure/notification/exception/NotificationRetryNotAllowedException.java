package com.beanstack.qure.notification.exception;

import java.util.UUID;

public class NotificationRetryNotAllowedException
        extends RuntimeException {

    public NotificationRetryNotAllowedException(
            UUID notificationId,
            String currentStatus
    ) {
        super(
                "Notification " + notificationId
                + " cannot be retried from status " + currentStatus
        );
    }
}