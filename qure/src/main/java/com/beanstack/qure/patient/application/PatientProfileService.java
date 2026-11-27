package com.beanstack.qure.patient.application;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.beanstack.qure.identity.domain.Role;
import com.beanstack.qure.identity.domain.User;
import com.beanstack.qure.identity.infrastructure.UserRepository;

import com.beanstack.qure.patient.api.dto.PatientProfileRequest;
import com.beanstack.qure.patient.api.dto.PatientProfileResponse;
import com.beanstack.qure.patient.domain.PatientProfile;
import com.beanstack.qure.patient.infrastructure.PatientProfileRepository;

import com.beanstack.qure.patient.exception.PatientAccountNotFoundException;
import com.beanstack.qure.patient.exception.PatientProfileNotFoundException;
import com.beanstack.qure.patient.exception.InvalidPatientAccountException;

@Service
public class PatientProfileService {

    private final PatientProfileRepository patientProfileRepository;
    private final UserRepository userRepository;

    public PatientProfileService(
            PatientProfileRepository patientProfileRepository,
            UserRepository userRepository
    ) {
        this.patientProfileRepository = patientProfileRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public PatientProfileResponse createOrUpdateProfile(
            UUID userId,
            PatientProfileRequest request
    ) {

        validatePatientAccount(userId);

        PatientProfile profile = patientProfileRepository
                .findByUserId(userId)
                .orElseGet(() -> new PatientProfile(userId));

        profile.updateProfile(
                request.firstName().trim(),
                request.lastName().trim(),
                request.dateOfBirth(),
                request.gender(),
                normalize(request.phoneNumber()),
                normalize(request.addressLine()),
                normalize(request.city()),
                normalize(request.state()),
                normalize(request.postalCode())
        );

        PatientProfile savedProfile =
                patientProfileRepository.save(profile);

        return mapToResponse(savedProfile);
    }

    @Transactional(readOnly = true)
    public PatientProfileResponse getProfile(UUID userId) {

        validatePatientAccount(userId);

        PatientProfile profile = patientProfileRepository
                .findByUserId(userId)
                .orElseThrow(PatientProfileNotFoundException::new);

        return mapToResponse(profile);
    }

    private void validatePatientAccount(UUID userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(PatientAccountNotFoundException::new);

        if (user.getRole() != Role.PATIENT) {
            throw new InvalidPatientAccountException();
        }

        if (!user.isActive() || !user.isEmailVerified()) {
            throw new InvalidPatientAccountException();
        }
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }

    private PatientProfileResponse mapToResponse(
            PatientProfile profile
    ) {
        return new PatientProfileResponse(
                profile.getId(),
                profile.getUserId(),
                profile.getFirstName(),
                profile.getLastName(),
                profile.getDateOfBirth(),
                profile.getGender(),
                profile.getPhoneNumber(),
                profile.getAddressLine(),
                profile.getCity(),
                profile.getState(),
                profile.getPostalCode(),
                profile.getCreatedAt(),
                profile.getUpdatedAt()
        );
    }
}