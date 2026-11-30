package com.beanstack.qure.common.exception;

public class AppointmentCancellationNotAllowedException
        extends RuntimeException {

    public AppointmentCancellationNotAllowedException(String message) {
        super(message);
    }
}