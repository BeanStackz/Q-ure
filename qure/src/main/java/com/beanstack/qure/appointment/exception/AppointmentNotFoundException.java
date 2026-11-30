package com.beanstack.qure.appointment.exception;

public class AppointmentNotFoundException extends RuntimeException {
    
    public AppointmentNotFoundException(String message) {
        super(message);
    }
    public AppointmentNotFoundException() {
        super("Appointment not found");
    }
}
