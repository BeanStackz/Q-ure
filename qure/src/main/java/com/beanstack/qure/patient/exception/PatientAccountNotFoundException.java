package com.beanstack.qure.patient.exception;

public class PatientAccountNotFoundException extends RuntimeException {

    public PatientAccountNotFoundException() {
        super("Patient account not found");
    }
}