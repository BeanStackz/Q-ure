package com.beanstack.qure.patient.api.dto;

import java.util.List;

public record PatientSummaryResponse(

    PatientProfileResponse patientProfile,

    MedicalProfileResponse medicalProfile,

    List<AllergyResponse> allergies,

    List<ConditionResponse> conditions,

    List<MedicationResponse> medications

) {}