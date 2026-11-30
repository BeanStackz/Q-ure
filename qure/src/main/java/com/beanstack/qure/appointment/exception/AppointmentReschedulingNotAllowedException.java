package com.beanstack.qure.appointment.exception;

public class AppointmentReschedulingNotAllowedException extends RuntimeException {
    
    public AppointmentReschedulingNotAllowedException(String message) {
        super(message);
    }
}
