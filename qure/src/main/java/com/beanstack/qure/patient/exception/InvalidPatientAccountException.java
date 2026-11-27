package com.beanstack.qure.patient.exception;

public class InvalidPatientAccountException extends RuntimeException {

    public InvalidPatientAccountException() {
        super("This account is not eligible for patient operations");
    }
}