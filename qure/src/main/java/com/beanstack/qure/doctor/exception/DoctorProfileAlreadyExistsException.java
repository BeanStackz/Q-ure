package com.beanstack.qure.doctor.exception;

public class DoctorProfileAlreadyExistsException extends RuntimeException {
    
    public DoctorProfileAlreadyExistsException() {
        super("Doctor profile already exists");
    }
}
