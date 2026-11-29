package com.beanstack.qure.doctor.exception;

public class DoctorAccountNotFoundException extends RuntimeException {

    public DoctorAccountNotFoundException() {
        super("Doctor account not found");
    }
}