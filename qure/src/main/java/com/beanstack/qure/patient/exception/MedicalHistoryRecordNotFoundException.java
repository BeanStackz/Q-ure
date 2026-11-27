package com.beanstack.qure.patient.exception;

public class MedicalHistoryRecordNotFoundException
        extends RuntimeException {

    public MedicalHistoryRecordNotFoundException() {
        super("Medical history record not found");
    }
}