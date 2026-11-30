package com.beanstack.qure.appointment.exception;

public class AppointmentBookingConflictException extends RuntimeException {
    
    public AppointmentBookingConflictException(String message) {
        super(message);
    }
}
