package com.beanstack.qure.doctor.exception;

public class DoctorProfileNotFoundException extends RuntimeException {
    
    public DoctorProfileNotFoundException(String message) {
        super(message);
    }
    public DoctorProfileNotFoundException() {
        super("Doctor profile not found");
    }
}
