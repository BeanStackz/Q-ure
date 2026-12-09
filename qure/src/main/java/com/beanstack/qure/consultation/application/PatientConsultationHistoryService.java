
package com.beanstack.qure.consultation.application;

import com.beanstack.qure.consultation.api.dto.ClinicalNoteResponse;
import com.beanstack.qure.consultation.api.dto.ConsultationDiagnosisResponse;
import com.beanstack.qure.consultation.api.dto.ConsultationVitalsResponse;
import com.beanstack.qure.consultation.api.dto.PatientClinicalAmendmentResponse;
import com.beanstack.qure.consultation.api.dto.PatientConsultationDetailResponse;
import com.beanstack.qure.consultation.api.dto.PatientConsultationHistoryPageResponse;
import com.beanstack.qure.consultation.api.dto.PatientConsultationSummaryResponse;
import com.beanstack.qure.consultation.api.dto.PrescriptionItemResponse;
import com.beanstack.qure.consultation.api.dto.PrescriptionResponse;
import com.beanstack.qure.consultation.domain.*;
import com.beanstack.qure.consultation.infrastructure.*;
import com.beanstack.qure.doctor.domain.DoctorProfile;
import com.beanstack.qure.doctor.infrastructure.DoctorProfileRepository;
import com.beanstack.qure.identity.domain.Role;
import com.beanstack.qure.identity.domain.User;
import com.beanstack.qure.identity.infrastructure.UserRepository;
import com.beanstack.qure.patient.domain.PatientProfile;
import com.beanstack.qure.patient.infrastructure.PatientProfileRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
public class PatientConsultationHistoryService {

    private static final int MAX_PAGE_SIZE = 50;

    private final ConsultationRepository consultationRepository;
    private final PatientProfileRepository patientProfileRepository;
    private final DoctorProfileRepository doctorProfileRepository;
    private final ClinicalNoteRepository clinicalNoteRepository;
    private final ConsultationDiagnosisRepository diagnosisRepository;
    private final ConsultationVitalsRepository vitalsRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final PrescriptionItemRepository prescriptionItemRepository;
    private final UserRepository userRepository;
    private final ClinicalRecordAccessAuditService accessAuditService;
    private final ClinicalRecordAmendmentRepository amendmentRepository;

    public PatientConsultationHistoryService(
            ConsultationRepository consultationRepository,
            PatientProfileRepository patientProfileRepository,
            DoctorProfileRepository doctorProfileRepository,
            ClinicalNoteRepository clinicalNoteRepository,
            ConsultationDiagnosisRepository diagnosisRepository,
            ConsultationVitalsRepository vitalsRepository,
            PrescriptionRepository prescriptionRepository,
            PrescriptionItemRepository prescriptionItemRepository,
            UserRepository userRepository,
            ClinicalRecordAccessAuditService accessAuditService,
            ClinicalRecordAmendmentRepository amendmentRepository
    ) {
        this.consultationRepository = consultationRepository;
        this.patientProfileRepository = patientProfileRepository;
        this.doctorProfileRepository = doctorProfileRepository;
        this.clinicalNoteRepository = clinicalNoteRepository;
        this.diagnosisRepository = diagnosisRepository;
        this.vitalsRepository = vitalsRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.prescriptionItemRepository = prescriptionItemRepository;
        this.userRepository = userRepository;
        this.accessAuditService = accessAuditService;
        this.amendmentRepository = amendmentRepository;
    }

    @Transactional(readOnly = true)
    public PatientConsultationHistoryPageResponse getHistory(
            UUID patientUserId,
            int page,
            int size
    ) {
        validatePagination(page, size);

        UUID patientProfileId = getAuthorizedPatientProfileId(
                patientUserId
        );

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "startedAt")
        );

        Page<Consultation> consultations =
                consultationRepository
                        .findByPatientProfileIdAndStatusOrderByStartedAtDesc(
                                patientProfileId,
                                ConsultationStatus.COMPLETED,
                                pageable
                        );

        List<PatientConsultationSummaryResponse> content =
                consultations.getContent()
                        .stream()
                        .map(this::toSummaryResponse)
                        .toList();

        return new PatientConsultationHistoryPageResponse(
                content,
                consultations.getNumber(),
                consultations.getSize(),
                consultations.getTotalElements(),
                consultations.getTotalPages(),
                consultations.isFirst(),
                consultations.isLast()
        );
    }

    @Transactional(readOnly = true)
    public PatientConsultationDetailResponse getConsultationDetails(
            UUID patientUserId,
            UUID consultationId
    ) {
        UUID patientProfileId = getAuthorizedPatientProfileId(
                patientUserId
        );

        Consultation consultation = consultationRepository
                .findByIdAndPatientProfileIdAndStatus(
                        consultationId,
                        patientProfileId,
                        ConsultationStatus.COMPLETED
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Consultation not found"
                ));

        DoctorProfile doctor = doctorProfileRepository
                .findById(consultation.getDoctorProfileId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Doctor profile not found"
                ));

        ClinicalNoteResponse clinicalNote =
                clinicalNoteRepository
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

        ConsultationVitalsResponse vitals =
                vitalsRepository
                        .findByConsultationId(consultationId)
                        .map(this::toVitalsResponse)
                        .orElse(null);

        PrescriptionResponse prescription =
                prescriptionRepository
                        .findByConsultationId(consultationId)
                        .filter(p -> p.getStatus()
                                == PrescriptionStatus.FINALIZED)
                        .map(this::toPrescriptionResponse)
                        .orElse(null);

        List<PatientClinicalAmendmentResponse> amendments =
                amendmentRepository
                        .findByConsultationIdOrderByCreatedAtDesc(
                                consultationId
                        )
                        .stream()
                        .map(this::toPatientAmendmentResponse)
                        .toList();

        accessAuditService.recordAccess(
                consultationId,
                patientUserId,
                ClinicalRecordAccessorRole.PATIENT
        );

        return new PatientConsultationDetailResponse(
                consultation.getId(),
                consultation.getAppointmentId(),
                doctor.getDisplayName(),
                doctor.getSpecialization(),
                consultation.getStatus(),
                consultation.getStartedAt(),
                consultation.getCompletedAt(),
                clinicalNote,
                diagnoses,
                vitals,
                prescription,
                amendments
        );
    }

    private UUID getAuthorizedPatientProfileId(UUID patientUserId) {
        User patient = userRepository.findById(patientUserId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Patient account not found"
                ));

        if (patient.getRole() != Role.PATIENT
                || !patient.isActive()
                || !patient.isEmailVerified()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Patient account is not authorized"
            );
        }

        PatientProfile profile = patientProfileRepository
                .findByUserId(patientUserId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Patient profile not found"
                ));

        return profile.getId();
    }

    private void validatePagination(int page, int size) {
        if (page < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Page number cannot be negative"
            );
        }

        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Page size must be between 1 and 50"
            );
        }
    }

    private PatientConsultationSummaryResponse toSummaryResponse(
            Consultation consultation
    ) {
        DoctorProfile doctor = doctorProfileRepository
                .findById(consultation.getDoctorProfileId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Doctor profile not found"
                ));

        return new PatientConsultationSummaryResponse(
                consultation.getId(),
                consultation.getAppointmentId(),
                doctor.getDisplayName(),
                doctor.getSpecialization(),
                consultation.getStatus(),
                consultation.getStartedAt(),
                consultation.getCompletedAt()
        );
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

    private ConsultationVitalsResponse toVitalsResponse(
            ConsultationVitals vitals
    ) {
        return new ConsultationVitalsResponse(
                vitals.getId(),
                vitals.getConsultationId(),
                vitals.getRecordedByUserId(),
                vitals.getSystolicBp(),
                vitals.getDiastolicBp(),
                vitals.getHeartRate(),
                vitals.getTemperatureCelsius(),
                vitals.getRespiratoryRate(),
                vitals.getOxygenSaturation(),
                vitals.getHeightCm(),
                vitals.getWeightKg(),
                vitals.getBmi(),
                vitals.getRecordedAt(),
                vitals.getCreatedAt(),
                vitals.getUpdatedAt()
        );
    }

    private PrescriptionResponse toPrescriptionResponse(
            Prescription prescription
    ) {
        List<PrescriptionItemResponse> items =
                prescriptionItemRepository
                        .findByPrescriptionIdOrderByCreatedAtAsc(
                                prescription.getId()
                        )
                        .stream()
                        .map(this::toPrescriptionItemResponse)
                        .toList();

        return new PrescriptionResponse(
                prescription.getId(),
                prescription.getConsultationId(),
                prescription.getPrescribedByUserId(),
                prescription.getStatus(),
                prescription.getCreatedAt(),
                prescription.getUpdatedAt(),
                prescription.getFinalizedAt(),
                items
        );
    }

    private PrescriptionItemResponse toPrescriptionItemResponse(
            PrescriptionItem item
    ) {
        return new PrescriptionItemResponse(
                item.getId(),
                item.getPrescriptionId(),
                item.getMedicineName(),
                item.getStrength(),
                item.getDosage(),
                item.getRoute(),
                item.getFrequency(),
                item.getDurationDays(),
                item.getQuantity(),
                item.getInstructions(),
                item.getCreatedAt(),
                item.getUpdatedAt()
        );
    }

    private PatientClinicalAmendmentResponse toPatientAmendmentResponse(
            ClinicalRecordAmendment amendment
    ) {
        return new PatientClinicalAmendmentResponse(
                amendment.getId(),
                amendment.getTargetType(),
                amendment.getTargetRecordId(),
                amendment.getAmendmentText(),
                amendment.getReason(),
                amendment.getCreatedAt()
        );
    }
}
