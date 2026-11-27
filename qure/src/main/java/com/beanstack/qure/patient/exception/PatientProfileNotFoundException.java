package com.beanstack.qure.patient.exception;

public class PatientProfileNotFoundException extends RuntimeException {

    public PatientProfileNotFoundException() {
        super("Patient profile not found");
    }
}