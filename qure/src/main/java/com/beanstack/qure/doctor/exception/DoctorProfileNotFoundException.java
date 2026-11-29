package com.beanstack.qure.doctor.exception;

public class DoctorProfileNotFoundException extends RuntimeException {
    
    public DoctorProfileNotFoundException() {
        super("Doctor profile not found");
    }
}
