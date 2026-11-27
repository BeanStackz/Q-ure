package com.beanstack.qure.patient.application;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.beanstack.qure.patient.api.dto.MedicalProfileRequest;
import com.beanstack.qure.patient.api.dto.MedicalProfileResponse;

import com.beanstack.qure.patient.domain.MedicalProfile;
import com.beanstack.qure.patient.domain.PatientProfile;

import com.beanstack.qure.patient.infrastructure.MedicalProfileRepository;
import com.beanstack.qure.patient.infrastructure.PatientProfileRepository;
import com.beanstack.qure.patient.exception.MedicalProfileNotFoundException;
import com.beanstack.qure.patient.exception.PatientProfileNotFoundException;

@Service
public class MedicalProfileService {

    private final MedicalProfileRepository medicalProfileRepository;
    private final PatientProfileRepository patientProfileRepository;

    public MedicalProfileService(
            MedicalProfileRepository medicalProfileRepository,
            PatientProfileRepository patientProfileRepository
    ) {
        this.medicalProfileRepository = medicalProfileRepository;
        this.patientProfileRepository = patientProfileRepository;
    }

    @Transactional
    public MedicalProfileResponse createOrUpdate(
            UUID userId,
            MedicalProfileRequest request
    ) {

        PatientProfile patientProfile = patientProfileRepository
                .findByUserId(userId)
                .orElseThrow(PatientProfileNotFoundException::new);

        MedicalProfile medicalProfile = medicalProfileRepository
                .findByPatientProfileId(patientProfile.getId())
                .orElseGet(() -> new MedicalProfile(patientProfile.getId()));

        medicalProfile.update(
                request.bloodGroup(),
                normalize(request.emergencyContactName()),
                normalize(request.emergencyContactPhone()),
                normalize(request.emergencyContactRelationship())
        );

        MedicalProfile saved =
                medicalProfileRepository.save(medicalProfile);

        return mapToResponse(saved);
    }

    @Transactional(readOnly = true)
    public MedicalProfileResponse getMedicalProfile(UUID userId) {

        PatientProfile patientProfile = patientProfileRepository
                .findByUserId(userId)
                .orElseThrow(PatientProfileNotFoundException::new);

        MedicalProfile medicalProfile = medicalProfileRepository
                .findByPatientProfileId(patientProfile.getId())
                .orElseThrow(MedicalProfileNotFoundException::new);

        return mapToResponse(medicalProfile);
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }

    private MedicalProfileResponse mapToResponse(
            MedicalProfile profile
    ) {
        return new MedicalProfileResponse(
                profile.getId(),
                profile.getPatientProfileId(),
                profile.getBloodGroup(),
                profile.getEmergencyContactName(),
                profile.getEmergencyContactPhone(),
                profile.getEmergencyContactRelationship(),
                profile.getCreatedAt(),
                profile.getUpdatedAt()
        );
    }

    @Transactional(readOnly = true)
	public MedicalProfileResponse getMedicalProfileIfExists(UUID userId) {

		PatientProfile patientProfile = patientProfileRepository
				.findByUserId(userId)
				.orElseThrow(PatientProfileNotFoundException::new);

		return medicalProfileRepository
				.findByPatientProfileId(patientProfile.getId())
				.map(this::mapToResponse)
				.orElse(null);
	}
}