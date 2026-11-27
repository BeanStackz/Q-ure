package com.beanstack.qure.patient.application;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.beanstack.qure.patient.api.dto.PatientSummaryResponse;

@Service
public class PatientSummaryService {

    private final PatientProfileService patientProfileService;
    private final MedicalProfileService medicalProfileService;
    private final MedicalHistoryService medicalHistoryService;

    public PatientSummaryService(
            PatientProfileService patientProfileService,
            MedicalProfileService medicalProfileService,
            MedicalHistoryService medicalHistoryService
    ) {
        this.patientProfileService = patientProfileService;
        this.medicalProfileService = medicalProfileService;
        this.medicalHistoryService = medicalHistoryService;
    }

    @Transactional(readOnly = true)
    public PatientSummaryResponse getSummary(UUID userId) {

        var patientProfile =
                patientProfileService.getProfile(userId);

        var medicalProfile =
                medicalProfileService.getMedicalProfileIfExists(userId);

        var allergies =
                medicalHistoryService.getAllergies(userId);

        var conditions =
                medicalHistoryService.getConditions(userId);

        var medications =
                medicalHistoryService.getMedications(userId);

        return new PatientSummaryResponse(
                patientProfile,
                medicalProfile,
                allergies,
                conditions,
                medications
        );
    }
}