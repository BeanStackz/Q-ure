package com.beanstack.qure.patient.exception;

public class MedicalProfileNotFoundException extends RuntimeException {

    public MedicalProfileNotFoundException() {
        super("Medical profile not found");
    }
}