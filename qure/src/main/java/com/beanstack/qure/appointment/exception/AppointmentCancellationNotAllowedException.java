package com.beanstack.qure.appointment.exception;

public class AppointmentCancellationNotAllowedException extends RuntimeException {
    
    public AppointmentCancellationNotAllowedException(String message) {
        super(message);
    }
}
