package com.beanstack.qure.appointment.exception;

public class PatientProfileRequiredException extends RuntimeException {
    
    public PatientProfileRequiredException(String message) {
        super(message);
    }
    public PatientProfileRequiredException() {
        super("Patient profile is required");
    }
}
