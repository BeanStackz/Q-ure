package com.beanstack.qure.patient.application;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.beanstack.qure.patient.api.dto.*;

import com.beanstack.qure.patient.domain.*;

import com.beanstack.qure.patient.infrastructure.*;
import com.beanstack.qure.patient.exception.MedicalHistoryRecordNotFoundException;
import com.beanstack.qure.patient.exception.PatientProfileNotFoundException;

@Service
public class MedicalHistoryService {

    private final PatientProfileRepository patientProfileRepository;
    private final PatientAllergyRepository allergyRepository;
    private final PatientConditionRepository conditionRepository;
    private final PatientMedicationRepository medicationRepository;

    public MedicalHistoryService(
            PatientProfileRepository patientProfileRepository,
            PatientAllergyRepository allergyRepository,
            PatientConditionRepository conditionRepository,
            PatientMedicationRepository medicationRepository
    ) {
        this.patientProfileRepository = patientProfileRepository;
        this.allergyRepository = allergyRepository;
        this.conditionRepository = conditionRepository;
        this.medicationRepository = medicationRepository;
    }

    private UUID getPatientProfileId(UUID userId) {
        return patientProfileRepository.findByUserId(userId)
                .orElseThrow(PatientProfileNotFoundException::new)
                .getId();
    }

    private String normalize(String value) {
        return value == null || value.isBlank()
                ? null
                : value.trim();
    }

    // ---------------- ALLERGIES ----------------

    @Transactional
    public AllergyResponse createAllergy(
            UUID userId,
            AllergyRequest request
    ) {
        UUID profileId = getPatientProfileId(userId);

        PatientAllergy allergy = new PatientAllergy(profileId);

        allergy.update(
                request.substance().trim(),
                normalize(request.reaction()),
                request.severity(),
                normalize(request.notes())
        );

        return mapAllergy(allergyRepository.save(allergy));
    }

    @Transactional(readOnly = true)
    public List<AllergyResponse> getAllergies(UUID userId) {
        UUID profileId = getPatientProfileId(userId);

        return allergyRepository
                .findAllByPatientProfileIdAndActiveTrue(profileId)
                .stream()
                .map(this::mapAllergy)
                .toList();
    }

    @Transactional
    public AllergyResponse updateAllergy(
            UUID userId,
            UUID allergyId,
            AllergyRequest request
    ) {
        UUID profileId = getPatientProfileId(userId);

        PatientAllergy allergy = allergyRepository
                .findByIdAndPatientProfileIdAndActiveTrue(
                        allergyId, profileId
                )
                .orElseThrow(MedicalHistoryRecordNotFoundException::new);

        allergy.update(
                request.substance().trim(),
                normalize(request.reaction()),
                request.severity(),
                normalize(request.notes())
        );

        return mapAllergy(allergy);
    }

    @Transactional
    public void archiveAllergy(UUID userId, UUID allergyId) {
        UUID profileId = getPatientProfileId(userId);

        PatientAllergy allergy = allergyRepository
                .findByIdAndPatientProfileIdAndActiveTrue(
                        allergyId, profileId
                )
                .orElseThrow(MedicalHistoryRecordNotFoundException::new);

        allergy.archive();
    }

    // ---------------- CONDITIONS ----------------

    @Transactional
    public ConditionResponse createCondition(
            UUID userId,
            ConditionRequest request
    ) {
        UUID profileId = getPatientProfileId(userId);

        PatientCondition condition = new PatientCondition(profileId);

        condition.update(
                request.conditionName().trim(),
                request.diagnosisDate(),
                request.status(),
                normalize(request.notes())
        );

        return mapCondition(conditionRepository.save(condition));
    }

    @Transactional(readOnly = true)
    public List<ConditionResponse> getConditions(UUID userId) {
        UUID profileId = getPatientProfileId(userId);

        return conditionRepository
                .findAllByPatientProfileIdAndActiveTrue(profileId)
                .stream()
                .map(this::mapCondition)
                .toList();
    }

    @Transactional
    public ConditionResponse updateCondition(
            UUID userId,
            UUID conditionId,
            ConditionRequest request
    ) {
        UUID profileId = getPatientProfileId(userId);

        PatientCondition condition = conditionRepository
                .findByIdAndPatientProfileIdAndActiveTrue(
                        conditionId, profileId
                )
                .orElseThrow(MedicalHistoryRecordNotFoundException::new);

        condition.update(
                request.conditionName().trim(),
                request.diagnosisDate(),
                request.status(),
                normalize(request.notes())
        );

        return mapCondition(condition);
    }

    @Transactional
    public void archiveCondition(UUID userId, UUID conditionId) {
        UUID profileId = getPatientProfileId(userId);

        PatientCondition condition = conditionRepository
                .findByIdAndPatientProfileIdAndActiveTrue(
                        conditionId, profileId
                )
                .orElseThrow(MedicalHistoryRecordNotFoundException::new);

        condition.archive();
    }

    // ---------------- MEDICATIONS ----------------

    @Transactional
    public MedicationResponse createMedication(
            UUID userId,
            MedicationRequest request
    ) {
        validateMedicationDates(request);

        UUID profileId = getPatientProfileId(userId);

        PatientMedication medication = new PatientMedication(profileId);

        medication.update(
                request.medicationName().trim(),
                request.dosage().trim(),
                request.frequency().trim(),
                normalize(request.route()),
                request.startDate(),
                request.endDate(),
                request.status(),
                normalize(request.notes())
        );

        return mapMedication(medicationRepository.save(medication));
    }

    @Transactional(readOnly = true)
    public List<MedicationResponse> getMedications(UUID userId) {
        UUID profileId = getPatientProfileId(userId);

        return medicationRepository
                .findAllByPatientProfileIdAndActiveTrue(profileId)
                .stream()
                .map(this::mapMedication)
                .toList();
    }

    @Transactional
    public MedicationResponse updateMedication(
            UUID userId,
            UUID medicationId,
            MedicationRequest request
    ) {
        validateMedicationDates(request);

        UUID profileId = getPatientProfileId(userId);

        PatientMedication medication = medicationRepository
                .findByIdAndPatientProfileIdAndActiveTrue(
                        medicationId, profileId
                )
                .orElseThrow(MedicalHistoryRecordNotFoundException::new);

        medication.update(
                request.medicationName().trim(),
                request.dosage().trim(),
                request.frequency().trim(),
                normalize(request.route()),
                request.startDate(),
                request.endDate(),
                request.status(),
                normalize(request.notes())
        );

        return mapMedication(medication);
    }

    @Transactional
    public void archiveMedication(UUID userId, UUID medicationId) {
        UUID profileId = getPatientProfileId(userId);

        PatientMedication medication = medicationRepository
                .findByIdAndPatientProfileIdAndActiveTrue(
                        medicationId, profileId
                )
                .orElseThrow(MedicalHistoryRecordNotFoundException::new);

        medication.archive();
    }

    // ---------------- VALIDATION ----------------

    private void validateMedicationDates(MedicationRequest request) {
        if (request.endDate() != null
                && request.endDate().isBefore(request.startDate())) {
            throw new IllegalArgumentException(
                    "Medication end date cannot be before start date"
            );
        }
    }

    // ---------------- MAPPERS ----------------

    private AllergyResponse mapAllergy(PatientAllergy allergy) {
        return new AllergyResponse(
                allergy.getId(),
                allergy.getSubstance(),
                allergy.getReaction(),
                allergy.getSeverity(),
                allergy.getNotes(),
                allergy.getCreatedAt(),
                allergy.getUpdatedAt()
        );
    }

    private ConditionResponse mapCondition(PatientCondition condition) {
        return new ConditionResponse(
                condition.getId(),
                condition.getConditionName(),
                condition.getDiagnosisDate(),
                condition.getStatus(),
                condition.getNotes(),
                condition.getCreatedAt(),
                condition.getUpdatedAt()
        );
    }

    private MedicationResponse mapMedication(
            PatientMedication medication
    ) {
        return new MedicationResponse(
                medication.getId(),
                medication.getMedicationName(),
                medication.getDosage(),
                medication.getFrequency(),
                medication.getRoute(),
                medication.getStartDate(),
                medication.getEndDate(),
                medication.getStatus(),
                medication.getNotes(),
                medication.getCreatedAt(),
                medication.getUpdatedAt()
        );
    }
}