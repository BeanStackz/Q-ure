
package com.beanstack.qure.ai.context;

import com.beanstack.qure.consultation.application.ClinicalRecordAccessAuditService;
import com.beanstack.qure.consultation.domain.*;
import com.beanstack.qure.consultation.infrastructure.*;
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
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Component
public class ConsultationContextBuilder {

    private final ConsultationRepository consultationRepository;
    private final ClinicalNoteRepository clinicalNoteRepository;
    private final ConsultationDiagnosisRepository diagnosisRepository;
    private final ConsultationVitalsRepository vitalsRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final PrescriptionItemRepository prescriptionItemRepository;
    private final ClinicalRecordAmendmentRepository amendmentRepository;

    private final DoctorProfileRepository doctorProfileRepository;
    private final UserRepository userRepository;

    private final ClinicalRecordAccessAuditService accessAuditService;

    public ConsultationContextBuilder(
            ConsultationRepository consultationRepository,
            ClinicalNoteRepository clinicalNoteRepository,
            ConsultationDiagnosisRepository diagnosisRepository,
            ConsultationVitalsRepository vitalsRepository,
            PrescriptionRepository prescriptionRepository,
            PrescriptionItemRepository prescriptionItemRepository,
            ClinicalRecordAmendmentRepository amendmentRepository,
            DoctorProfileRepository doctorProfileRepository,
            UserRepository userRepository,
            ClinicalRecordAccessAuditService accessAuditService
    ) {
        this.consultationRepository = consultationRepository;
        this.clinicalNoteRepository = clinicalNoteRepository;
        this.diagnosisRepository = diagnosisRepository;
        this.vitalsRepository = vitalsRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.prescriptionItemRepository = prescriptionItemRepository;
        this.amendmentRepository = amendmentRepository;
        this.doctorProfileRepository = doctorProfileRepository;
        this.userRepository = userRepository;
        this.accessAuditService = accessAuditService;
    }

    @Transactional(readOnly = true)
    public ConsultationAiContext build(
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

        // Prevent doctors from accessing another doctor's consultation.
        if (!consultation.getDoctorProfileId()
                .equals(doctorProfile.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Consultation not found"
            );
        }

        // Only completed consultations can be summarized.
        if (consultation.getStatus() != ConsultationStatus.COMPLETED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "AI summaries can only be generated for completed consultations"
            );
        }

        // Audit only after authorization succeeds.
        accessAuditService.recordAccess(
                consultationId,
                doctorUserId,
                ClinicalRecordAccessorRole.DOCTOR
        );

        ConsultationAiContext.ClinicalNoteContext noteContext =
                buildClinicalNoteContext(consultationId);

        List<ConsultationAiContext.DiagnosisContext> diagnoses =
                buildDiagnosisContexts(consultationId);

        ConsultationAiContext.VitalsContext vitals =
                buildVitalsContext(consultationId);

        ConsultationAiContext.PrescriptionContext prescription =
                buildPrescriptionContext(consultationId);

        List<ConsultationAiContext.AmendmentContext> amendments =
                buildAmendmentContexts(consultationId);

        return new ConsultationAiContext(
                consultation.getId(),
                consultation.getPatientProfileId(),
                consultation.getDoctorProfileId(),
                consultation.getStartedAt(),
                consultation.getCompletedAt(),
                noteContext,
                diagnoses,
                vitals,
                prescription,
                amendments
        );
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
                    "Doctor account is not eligible to access clinical records"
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

    private ConsultationAiContext.ClinicalNoteContext
    buildClinicalNoteContext(UUID consultationId) {

        return clinicalNoteRepository
                .findByConsultationId(consultationId)
                .map(note -> new ConsultationAiContext.ClinicalNoteContext(
                        note.getChiefComplaint(),
                        note.getHistoryOfPresentIllness(),
                        note.getExaminationNotes(),
                        note.getAssessment(),
                        note.getTreatmentPlan(),
                        note.getFollowUpInstructions()
                ))
                .orElse(null);
    }

    private List<ConsultationAiContext.DiagnosisContext>
    buildDiagnosisContexts(UUID consultationId) {

        return diagnosisRepository
                .findByConsultationIdOrderByCreatedAtAsc(consultationId)
                .stream()
                .map(diagnosis ->
                        new ConsultationAiContext.DiagnosisContext(
                                diagnosis.getDiagnosisName(),
                                diagnosis.getDiagnosisCode(),
                                diagnosis.getCodeSystem() == null
                                        ? null
                                        : diagnosis.getCodeSystem().name(),
                                diagnosis.getDiagnosisType().name(),
                                diagnosis.getClinicalNotes(),
                                diagnosis.getCreatedAt()
                        ))
                .toList();
    }

    private ConsultationAiContext.VitalsContext
    buildVitalsContext(UUID consultationId) {

        return vitalsRepository
                .findByConsultationId(consultationId)
                .map(vitals -> new ConsultationAiContext.VitalsContext(
                        vitals.getSystolicBp(),
                        vitals.getDiastolicBp(),
                        vitals.getHeartRate(),
                        vitals.getTemperatureCelsius(),
                        vitals.getRespiratoryRate(),
                        vitals.getOxygenSaturation(),
                        vitals.getHeightCm(),
                        vitals.getWeightKg(),
                        vitals.getBmi(),
                        vitals.getRecordedAt()
                ))
                .orElse(null);
    }

    private ConsultationAiContext.PrescriptionContext
    buildPrescriptionContext(UUID consultationId) {

        return prescriptionRepository
                .findByConsultationId(consultationId)
                .map(prescription -> {

                    List<ConsultationAiContext.PrescriptionItemContext>
                            items = prescriptionItemRepository
                            .findByPrescriptionIdOrderByCreatedAtAsc(
                                    prescription.getId()
                            )
                            .stream()
                            .map(item ->
                                    new ConsultationAiContext.PrescriptionItemContext(
                                            item.getMedicineName(),
                                            item.getStrength(),
                                            item.getDosage(),
                                            item.getRoute(),
                                            item.getFrequency(),
                                            item.getDurationDays(),
                                            item.getQuantity(),
                                            item.getInstructions()
                                    ))
                            .toList();

                    return new ConsultationAiContext.PrescriptionContext(
                            prescription.getStatus().name(),
                            prescription.getCreatedAt(),
                            prescription.getFinalizedAt(),
                            items
                    );
                })
                .orElse(null);
    }

    private List<ConsultationAiContext.AmendmentContext>
    buildAmendmentContexts(UUID consultationId) {

        return amendmentRepository
                .findByConsultationIdOrderByCreatedAtDesc(consultationId)
                .stream()
                .map(amendment ->
                        new ConsultationAiContext.AmendmentContext(
                                amendment.getTargetType().name(),
                                amendment.getTargetRecordId(),
                                amendment.getAmendmentText(),
                                amendment.getReason(),
                                amendment.getCreatedAt()
                        ))
                .toList();
    }

    @Transactional
	public ConsultationAiContext buildForGrantedPatientHistory(
			UUID doctorUserId,
			UUID patientProfileId,
			UUID consultationId
	) {
		// Validate the requesting doctor.
		getAuthorizedDoctorProfile(doctorUserId);

		// This query scopes the consultation to the authorized patient.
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

		// Audit each source consultation read.
		accessAuditService.recordAccess(
				consultationId,
				doctorUserId,
				ClinicalRecordAccessorRole.DOCTOR
		);

		return buildContext(consultation);
	}
	private ConsultationAiContext buildContext(
			Consultation consultation
	) {
		UUID consultationId = consultation.getId();

		ConsultationAiContext.ClinicalNoteContext noteContext =
				buildClinicalNoteContext(consultationId);

		List<ConsultationAiContext.DiagnosisContext> diagnoses =
				buildDiagnosisContexts(consultationId);

		ConsultationAiContext.VitalsContext vitals =
				buildVitalsContext(consultationId);

		ConsultationAiContext.PrescriptionContext prescription =
				buildPrescriptionContext(consultationId);

		List<ConsultationAiContext.AmendmentContext> amendments =
				buildAmendmentContexts(consultationId);

		return new ConsultationAiContext(
				consultation.getId(),
				consultation.getPatientProfileId(),
				consultation.getDoctorProfileId(),
				consultation.getStartedAt(),
				consultation.getCompletedAt(),
				noteContext,
				diagnoses,
				vitals,
				prescription,
				amendments
		);
	}
}
