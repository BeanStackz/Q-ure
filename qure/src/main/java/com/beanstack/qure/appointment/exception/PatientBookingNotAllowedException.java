package com.beanstack.qure.appointment.exception;

public class PatientBookingNotAllowedException extends RuntimeException {
    
    public PatientBookingNotAllowedException(String message) {
        super(message);
    }
}
