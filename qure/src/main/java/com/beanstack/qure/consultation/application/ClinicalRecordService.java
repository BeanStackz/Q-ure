
package com.beanstack.qure.consultation.application;

import com.beanstack.qure.consultation.api.dto.ClinicalNoteRequest;
import com.beanstack.qure.consultation.api.dto.ClinicalNoteResponse;
import com.beanstack.qure.consultation.api.dto.ClinicalRecordResponse;
import com.beanstack.qure.consultation.api.dto.ConsultationDiagnosisRequest;
import com.beanstack.qure.consultation.api.dto.ConsultationDiagnosisResponse;
import com.beanstack.qure.consultation.domain.ClinicalNote;
import com.beanstack.qure.consultation.domain.ClinicalRecordAccessorRole;
import com.beanstack.qure.consultation.domain.Consultation;
import com.beanstack.qure.consultation.domain.ConsultationDiagnosis;
import com.beanstack.qure.consultation.domain.ConsultationStatus;
import com.beanstack.qure.consultation.domain.DiagnosisType;
import com.beanstack.qure.consultation.infrastructure.ClinicalNoteRepository;
import com.beanstack.qure.consultation.infrastructure.ConsultationDiagnosisRepository;
import com.beanstack.qure.consultation.infrastructure.ConsultationRepository;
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
public class ClinicalRecordService {

    private final ConsultationRepository consultationRepository;
    private final ClinicalNoteRepository clinicalNoteRepository;
    private final ConsultationDiagnosisRepository diagnosisRepository;
    private final DoctorProfileRepository doctorProfileRepository;
    private final UserRepository userRepository;
    private final ClinicalRecordAccessAuditService accessAuditService;

    public ClinicalRecordService(
            ConsultationRepository consultationRepository,
            ClinicalNoteRepository clinicalNoteRepository,
            ConsultationDiagnosisRepository diagnosisRepository,
            DoctorProfileRepository doctorProfileRepository,
            UserRepository userRepository,
        ClinicalRecordAccessAuditService accessAuditService
    ) {
        this.consultationRepository = consultationRepository;
        this.clinicalNoteRepository = clinicalNoteRepository;
        this.diagnosisRepository = diagnosisRepository;
        this.doctorProfileRepository = doctorProfileRepository;
        this.userRepository = userRepository;
        this.accessAuditService = accessAuditService;
    }

    @Transactional
    public ClinicalNoteResponse saveClinicalNote(
            UUID doctorUserId,
            UUID consultationId,
            ClinicalNoteRequest request
    ) {
        Consultation consultation = getLockedConsultation(
                doctorUserId,
                consultationId
        );

        ensureConsultationInProgress(consultation);

        ClinicalNote note = clinicalNoteRepository
                .findByConsultationId(consultationId)
                .orElseGet(() -> new ClinicalNote(
                        consultationId,
                        doctorUserId,
                        request.chiefComplaint(),
                        request.historyOfPresentIllness(),
                        request.examinationNotes(),
                        request.assessment(),
                        request.treatmentPlan(),
                        request.followUpInstructions()
                ));

        if (note.getId() != null) {
            note.updateContent(
                    request.chiefComplaint(),
                    request.historyOfPresentIllness(),
                    request.examinationNotes(),
                    request.assessment(),
                    request.treatmentPlan(),
                    request.followUpInstructions()
            );
        }

        return toClinicalNoteResponse(
                clinicalNoteRepository.save(note)
        );
    }

    @Transactional
    public ConsultationDiagnosisResponse addDiagnosis(
            UUID doctorUserId,
            UUID consultationId,
            ConsultationDiagnosisRequest request
    ) {
        Consultation consultation = getLockedConsultation(
                doctorUserId,
                consultationId
        );

        ensureConsultationInProgress(consultation);

        if ((request.diagnosisCode() == null)
                != (request.codeSystem() == null)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Diagnosis code and code system must be provided together"
            );
        }

        if (request.diagnosisType() == DiagnosisType.PRIMARY
                && diagnosisRepository.existsByConsultationIdAndDiagnosisType(
                        consultationId,
                        DiagnosisType.PRIMARY
                )) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A primary diagnosis already exists for this consultation"
            );
        }

        ConsultationDiagnosis diagnosis = new ConsultationDiagnosis(
                consultationId,
                request.diagnosisName().trim(),
                request.diagnosisCode(),
                request.codeSystem(),
                request.diagnosisType(),
                request.clinicalNotes(),
                doctorUserId
        );

        return toDiagnosisResponse(
                diagnosisRepository.saveAndFlush(diagnosis)
        );
    }

    @Transactional(readOnly = true)
    public ClinicalRecordResponse getClinicalRecords(
            UUID doctorUserId,
            UUID consultationId
    ) {
        Consultation consultation = getAuthorizedConsultation(
                doctorUserId,
                consultationId
        );
        accessAuditService.recordAccess(
                consultationId,
                doctorUserId,
                ClinicalRecordAccessorRole.DOCTOR
        );

        ClinicalNoteResponse noteResponse = clinicalNoteRepository
                .findByConsultationId(consultationId)
                .map(this::toClinicalNoteResponse)
                .orElse(null);

        List<ConsultationDiagnosisResponse> diagnoses =
                diagnosisRepository
                        .findByConsultationIdOrderByCreatedAtAsc(
                                consultationId
                        )
                        .stream()
                        .map(this::toDiagnosisResponse)
                        .toList();

        return new ClinicalRecordResponse(
                consultation.getId(),
                noteResponse,
                diagnoses
        );
    }

    private Consultation getLockedConsultation(
            UUID doctorUserId,
            UUID consultationId
    ) {
        DoctorProfile doctorProfile =
                getAuthorizedDoctorProfile(doctorUserId);

        Consultation consultation = consultationRepository
                .findByIdForUpdate(consultationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Consultation not found"
                ));

        if (!consultation.getDoctorProfileId()
                .equals(doctorProfile.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Consultation not found"
            );
        }

        return consultation;
    }

    private Consultation getAuthorizedConsultation(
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

        if (!consultation.getDoctorProfileId()
                .equals(doctorProfile.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Consultation not found"
            );
        }

        return consultation;
    }

    private DoctorProfile getAuthorizedDoctorProfile(UUID doctorUserId) {

        User doctorUser = userRepository.findById(doctorUserId)
                .orElseThrow(DoctorAccountNotFoundException::new);

        if (doctorUser.getRole() != Role.DOCTOR
                || !doctorUser.isActive()
                || !doctorUser.isEmailVerified()) {
            throw new InvalidDoctorAccountException(
                    "Doctor account is not eligible to manage clinical records"
            );
        }

        DoctorProfile doctorProfile = doctorProfileRepository
                .findByUserId(doctorUserId)
                .orElseThrow(DoctorProfileNotFoundException::new);

        if (doctorProfile.getProfileStatus() != DoctorProfileStatus.APPROVED) {
            throw new InvalidDoctorAccountException(
                    "Doctor profile is not approved"
            );
        }

        return doctorProfile;
    }

    private void ensureConsultationInProgress(
            Consultation consultation
    ) {
        if (consultation.getStatus() != ConsultationStatus.IN_PROGRESS) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Clinical records can only be changed while consultation is in progress"
            );
        }
    }

    private ClinicalNoteResponse toClinicalNoteResponse(
            ClinicalNote note
    ) {
        return new ClinicalNoteResponse(
                note.getId(),
                note.getConsultationId(),
                note.getChiefComplaint(),
                note.getHistoryOfPresentIllness(),
                note.getExaminationNotes(),
                note.getAssessment(),
                note.getTreatmentPlan(),
                note.getFollowUpInstructions(),
                note.getCreatedByUserId(),
                note.getCreatedAt(),
                note.getUpdatedAt()
        );
    }

    private ConsultationDiagnosisResponse toDiagnosisResponse(
            ConsultationDiagnosis diagnosis
    ) {
        return new ConsultationDiagnosisResponse(
                diagnosis.getId(),
                diagnosis.getConsultationId(),
                diagnosis.getDiagnosisName(),
                diagnosis.getDiagnosisCode(),
                diagnosis.getCodeSystem(),
                diagnosis.getDiagnosisType(),
                diagnosis.getClinicalNotes(),
                diagnosis.getCreatedByUserId(),
                diagnosis.getCreatedAt()
        );
    }
}
