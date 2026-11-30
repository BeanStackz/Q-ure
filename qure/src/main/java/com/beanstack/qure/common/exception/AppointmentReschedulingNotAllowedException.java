package com.beanstack.qure.common.exception;

public class AppointmentReschedulingNotAllowedException
        extends RuntimeException {

    public AppointmentReschedulingNotAllowedException(String message) {
        super(message);
    }
}