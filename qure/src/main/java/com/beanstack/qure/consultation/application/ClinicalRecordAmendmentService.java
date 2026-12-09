package com.beanstack.qure.consultation.application;

import com.beanstack.qure.consultation.api.dto.ClinicalRecordAmendmentRequest;
import com.beanstack.qure.consultation.api.dto.ClinicalRecordAmendmentResponse;
import com.beanstack.qure.consultation.domain.ClinicalAmendmentTargetType;
import com.beanstack.qure.consultation.domain.ClinicalNote;
import com.beanstack.qure.consultation.domain.ClinicalRecordAmendment;
import com.beanstack.qure.consultation.domain.Consultation;
import com.beanstack.qure.consultation.domain.ConsultationDiagnosis;
import com.beanstack.qure.consultation.domain.ConsultationStatus;
import com.beanstack.qure.consultation.domain.ConsultationVitals;
import com.beanstack.qure.consultation.domain.Prescription;
import com.beanstack.qure.consultation.infrastructure.ClinicalNoteRepository;
import com.beanstack.qure.consultation.infrastructure.ClinicalRecordAmendmentRepository;
import com.beanstack.qure.consultation.infrastructure.ConsultationDiagnosisRepository;
import com.beanstack.qure.consultation.infrastructure.ConsultationRepository;
import com.beanstack.qure.consultation.infrastructure.ConsultationVitalsRepository;
import com.beanstack.qure.consultation.infrastructure.PrescriptionRepository;
import com.beanstack.qure.doctor.domain.DoctorProfile;
import com.beanstack.qure.doctor.domain.DoctorProfileStatus;
import com.beanstack.qure.doctor.exception.DoctorAccountNotFoundException;
import com.beanstack.qure.doctor.exception.DoctorProfileNotFoundException;
import com.beanstack.qure.doctor.exception.InvalidDoctorAccountException;
import com.beanstack.qure.doctor.infrastructure.DoctorProfileRepository;
import com.beanstack.qure.identity.domain.Role;
import com.beanstack.qure.identity.domain.User;
import com.beanstack.qure.identity.infrastructure.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
public class ClinicalRecordAmendmentService {

    private final ConsultationRepository consultationRepository;
    private final ClinicalRecordAmendmentRepository amendmentRepository;
    private final ClinicalNoteRepository clinicalNoteRepository;
    private final ConsultationDiagnosisRepository diagnosisRepository;
    private final ConsultationVitalsRepository vitalsRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final DoctorProfileRepository doctorProfileRepository;
    private final UserRepository userRepository;

    public ClinicalRecordAmendmentService(
            ConsultationRepository consultationRepository,
            ClinicalRecordAmendmentRepository amendmentRepository,
            ClinicalNoteRepository clinicalNoteRepository,
            ConsultationDiagnosisRepository diagnosisRepository,
            ConsultationVitalsRepository vitalsRepository,
            PrescriptionRepository prescriptionRepository,
            DoctorProfileRepository doctorProfileRepository,
            UserRepository userRepository
    ) {
        this.consultationRepository = consultationRepository;
        this.amendmentRepository = amendmentRepository;
        this.clinicalNoteRepository = clinicalNoteRepository;
        this.diagnosisRepository = diagnosisRepository;
        this.vitalsRepository = vitalsRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.doctorProfileRepository = doctorProfileRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ClinicalRecordAmendmentResponse createAmendment(
            UUID doctorUserId,
            UUID consultationId,
            ClinicalRecordAmendmentRequest request
    ) {
        DoctorProfile doctorProfile =
                getAuthorizedDoctorProfile(doctorUserId);

        Consultation consultation = consultationRepository
                .findByIdForUpdate(consultationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Consultation not found"
                ));

        ensureDoctorOwnsConsultation(doctorProfile, consultation);
        ensureConsultationCompleted(consultation);

        validateTargetRecord(
                consultationId,
                request.targetType(),
                request.targetRecordId()
        );

        ClinicalRecordAmendment amendment =
                new ClinicalRecordAmendment(
                        consultationId,
                        request.targetType(),
                        request.targetRecordId(),
                        request.amendmentText().trim(),
                        request.reason().trim(),
                        doctorUserId
                );

        return toResponse(amendmentRepository.save(amendment));
    }

    @Transactional(readOnly = true)
    public List<ClinicalRecordAmendmentResponse> getAmendments(
            UUID doctorUserId,
            UUID consultationId
    ) {
        DoctorProfile doctorProfile =
                getAuthorizedDoctorProfile(doctorUserId);

        Consultation consultation = consultationRepository
                .findById(consultationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Consultation not found"
                ));

        ensureDoctorOwnsConsultation(doctorProfile, consultation);
        ensureConsultationCompleted(consultation);

        return amendmentRepository
                .findByConsultationIdOrderByCreatedAtDesc(consultationId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private void validateTargetRecord(
            UUID consultationId,
            ClinicalAmendmentTargetType targetType,
            UUID targetRecordId
    ) {
        boolean belongsToConsultation = switch (targetType) {
            case CLINICAL_NOTE -> clinicalNoteRepository
                    .findById(targetRecordId)
                    .map(ClinicalNote::getConsultationId)
                    .filter(consultationId::equals)
                    .isPresent();

            case DIAGNOSIS -> diagnosisRepository
                    .findById(targetRecordId)
                    .map(ConsultationDiagnosis::getConsultationId)
                    .filter(consultationId::equals)
                    .isPresent();

            case VITALS -> vitalsRepository
                    .findById(targetRecordId)
                    .map(ConsultationVitals::getConsultationId)
                    .filter(consultationId::equals)
                    .isPresent();

            case PRESCRIPTION -> prescriptionRepository
                    .findById(targetRecordId)
                    .map(Prescription::getConsultationId)
                    .filter(consultationId::equals)
                    .isPresent();
        };

        if (!belongsToConsultation) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The target clinical record does not belong to this consultation"
            );
        }
    }

    private DoctorProfile getAuthorizedDoctorProfile(
            UUID doctorUserId
    ) {
        User doctorUser = userRepository.findById(doctorUserId)
                .orElseThrow(DoctorAccountNotFoundException::new);

        if (doctorUser.getRole() != Role.DOCTOR
                || !doctorUser.isActive()
                || !doctorUser.isEmailVerified()) {
            throw new InvalidDoctorAccountException(
                    "Doctor account is not eligible to amend clinical records"
            );
        }

        DoctorProfile doctorProfile = doctorProfileRepository
                .findByUserId(doctorUserId)
                .orElseThrow(DoctorProfileNotFoundException::new);

        if (doctorProfile.getProfileStatus()
                != DoctorProfileStatus.APPROVED) {
            throw new InvalidDoctorAccountException(
                    "Doctor profile is not approved"
            );
        }

        return doctorProfile;
    }

    private void ensureDoctorOwnsConsultation(
            DoctorProfile doctorProfile,
            Consultation consultation
    ) {
        if (!consultation.getDoctorProfileId()
                .equals(doctorProfile.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Consultation not found"
            );
        }
    }

    private void ensureConsultationCompleted(
            Consultation consultation
    ) {
        if (consultation.getStatus() != ConsultationStatus.COMPLETED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Amendments can only be added to completed consultations"
            );
        }
    }

    private ClinicalRecordAmendmentResponse toResponse(
            ClinicalRecordAmendment amendment
    ) {
        return new ClinicalRecordAmendmentResponse(
                amendment.getId(),
                amendment.getConsultationId(),
                amendment.getTargetType(),
                amendment.getTargetRecordId(),
                amendment.getAmendmentText(),
                amendment.getReason(),
                amendment.getAuthoredByUserId(),
                amendment.getCreatedAt()
        );
    }
}