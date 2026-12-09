package com.beanstack.qure.patient.application;

import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.beanstack.qure.doctor.domain.DoctorProfile;
import com.beanstack.qure.doctor.domain.DoctorProfileStatus;
import com.beanstack.qure.doctor.infrastructure.DoctorProfileRepository;
import com.beanstack.qure.identity.domain.Role;
import com.beanstack.qure.identity.domain.User;
import com.beanstack.qure.identity.infrastructure.UserRepository;
import com.beanstack.qure.patient.api.dto.PatientHistoryAccessGrantResponse;
import com.beanstack.qure.patient.domain.PatientHistoryAccessGrant;
import com.beanstack.qure.patient.domain.PatientProfile;
import com.beanstack.qure.patient.infrastructure.PatientHistoryAccessGrantRepository;
import com.beanstack.qure.patient.infrastructure.PatientProfileRepository;

@Service
public class PatientHistoryAccessGrantService {

    private final PatientHistoryAccessGrantRepository grantRepository;
    private final PatientProfileRepository patientProfileRepository;
    private final DoctorProfileRepository doctorProfileRepository;
    private final UserRepository userRepository;
    private final String consentVersion;

    public PatientHistoryAccessGrantService(
            PatientHistoryAccessGrantRepository grantRepository,
            PatientProfileRepository patientProfileRepository,
            DoctorProfileRepository doctorProfileRepository,
            UserRepository userRepository,
            @Value("${app.patient-history.consent-version:patient-history-access-v1}")
            String consentVersion
    ) {
        this.grantRepository = grantRepository;
        this.patientProfileRepository = patientProfileRepository;
        this.doctorProfileRepository = doctorProfileRepository;
        this.userRepository = userRepository;
        this.consentVersion = consentVersion;
    }

    @Transactional
    public PatientHistoryAccessGrantResponse grantAccess(
            UUID patientUserId,
            UUID doctorProfileId,
            Boolean accepted
    ) {
        if (!Boolean.TRUE.equals(accepted)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Explicit consent is required"
            );
        }

        PatientProfile patient = getAuthorizedPatientProfile(patientUserId);
        DoctorProfile doctor = getApprovedDoctor(doctorProfileId);

        boolean alreadyGranted = grantRepository
                .findByPatientProfileIdAndDoctorProfileIdAndRevokedAtIsNull(
                        patient.getId(),
                        doctor.getId()
                )
                .isPresent();

        if (alreadyGranted) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Active history access already exists for this doctor"
            );
        }

        PatientHistoryAccessGrant grant =
                new PatientHistoryAccessGrant(
                        patient.getId(),
                        doctor.getId(),
                        patientUserId,
                        consentVersion
                );

        try {
            PatientHistoryAccessGrant saved =
                    grantRepository.saveAndFlush(grant);

            return mapToResponse(saved, doctor);
        } catch (DataIntegrityViolationException exception) {
            // Protects against concurrent duplicate grant requests.
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An active history access grant already exists"
            );
        }
    }

    @Transactional(readOnly = true)
    public List<PatientHistoryAccessGrantResponse> getMyGrants(
            UUID patientUserId
    ) {
        PatientProfile patient = getAuthorizedPatientProfile(patientUserId);

        return grantRepository
                .findByPatientProfileIdOrderByGrantedAtDesc(patient.getId())
                .stream()
                .map(grant -> {
                    DoctorProfile doctor = doctorProfileRepository
                            .findById(grant.getDoctorProfileId())
                            .orElseThrow(() -> new ResponseStatusException(
                                    HttpStatus.NOT_FOUND,
                                    "Doctor profile not found"
                            ));

                    return mapToResponse(grant, doctor);
                })
                .toList();
    }

    @Transactional
    public void revokeAccess(
            UUID patientUserId,
            UUID grantId
    ) {
        PatientProfile patient = getAuthorizedPatientProfile(patientUserId);

        PatientHistoryAccessGrant grant = grantRepository
                .findByIdAndPatientProfileIdForUpdate(
                        grantId,
                        patient.getId()
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "History access grant not found"
                ));

        // DELETE is idempotent: revoking an already-revoked grant
        // does not create another state transition.
        if (!grant.isActive()) {
            return;
        }

        grant.revoke(patientUserId);
    }

    private PatientProfile getAuthorizedPatientProfile(UUID patientUserId) {
        User patientUser = userRepository.findById(patientUserId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Patient account not found"
                ));

        if (patientUser.getRole() != Role.PATIENT
                || !patientUser.isActive()
                || !patientUser.isEmailVerified()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Patient account is not eligible for this operation"
            );
        }

        return patientProfileRepository.findByUserId(patientUserId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Patient profile not found"
                ));
    }

    private DoctorProfile getApprovedDoctor(UUID doctorProfileId) {
        DoctorProfile doctor = doctorProfileRepository.findById(doctorProfileId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Doctor profile not found"
                ));

        User doctorUser = userRepository.findById(doctor.getUserId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Doctor account not found"
                ));

        if (doctorUser.getRole() != Role.DOCTOR
                || !doctorUser.isActive()
                || !doctorUser.isEmailVerified()
                || doctor.getProfileStatus() != DoctorProfileStatus.APPROVED) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Doctor is not eligible to receive history access"
            );
        }

        return doctor;
    }

    private PatientHistoryAccessGrantResponse mapToResponse(
            PatientHistoryAccessGrant grant,
            DoctorProfile doctor
    ) {
        return new PatientHistoryAccessGrantResponse(
                grant.getId(),
                doctor.getId(),
                doctor.getDisplayName(),
                doctor.getSpecialization(),
                grant.getConsentVersion(),
                grant.getGrantedAt(),
                grant.getRevokedAt(),
                grant.isActive()
        );
    }
}