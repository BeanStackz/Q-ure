package com.beanstack.qure.ai.context;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import com.beanstack.qure.consultation.domain.Consultation;
import com.beanstack.qure.consultation.domain.ConsultationStatus;
import com.beanstack.qure.consultation.infrastructure.ConsultationRepository;
import com.beanstack.qure.doctor.domain.DoctorProfile;
import com.beanstack.qure.doctor.domain.DoctorProfileStatus;
import com.beanstack.qure.doctor.infrastructure.DoctorProfileRepository;
import com.beanstack.qure.identity.domain.Role;
import com.beanstack.qure.identity.domain.User;
import com.beanstack.qure.identity.infrastructure.UserRepository;
import com.beanstack.qure.patient.domain.PatientProfile;
import com.beanstack.qure.patient.infrastructure.PatientHistoryAccessGrantRepository;
import com.beanstack.qure.patient.infrastructure.PatientProfileRepository;

@Component
public class PatientHistoryContextBuilder {

    private static final int MAX_CONSULTATIONS = 20;
    private static final int MAX_CONTEXT_BYTES = 64 * 1024;

    private final PatientHistoryAccessGrantRepository grantRepository;
    private final PatientProfileRepository patientProfileRepository;
    private final DoctorProfileRepository doctorProfileRepository;
    private final UserRepository userRepository;
    private final ConsultationRepository consultationRepository;

    private final ConsultationContextBuilder consultationContextBuilder;
    private final ClinicalContextSanitizer contextSanitizer;
    private final ConsultationContextFingerprint contextFingerprint;
    private final ObjectMapper objectMapper;

    public PatientHistoryContextBuilder(
            PatientHistoryAccessGrantRepository grantRepository,
            PatientProfileRepository patientProfileRepository,
            DoctorProfileRepository doctorProfileRepository,
            UserRepository userRepository,
            ConsultationRepository consultationRepository,
            ConsultationContextBuilder consultationContextBuilder,
            ClinicalContextSanitizer contextSanitizer,
            ConsultationContextFingerprint contextFingerprint,
            ObjectMapper objectMapper
    ) {
        this.grantRepository = grantRepository;
        this.patientProfileRepository = patientProfileRepository;
        this.doctorProfileRepository = doctorProfileRepository;
        this.userRepository = userRepository;
        this.consultationRepository = consultationRepository;
        this.consultationContextBuilder = consultationContextBuilder;
        this.contextSanitizer = contextSanitizer;
        this.contextFingerprint = contextFingerprint;
        this.objectMapper = objectMapper;
    }

    /*
     * This transaction intentionally holds the active consent row lock
     * while the authorized source records are retrieved and audited.
     *
     * Do not call Azure or any other remote service from this method.
     */
    @Transactional
    public PatientHistoryAiContext build(
            UUID doctorUserId,
            UUID patientProfileId
    ) {
        DoctorProfile doctor = getAuthorizedDoctor(doctorUserId);
        PatientProfile patient = getAuthorizedPatient(patientProfileId);

        // Consent must be active for this exact patient-doctor pair.
        grantRepository
                .findActiveGrantForUpdate(
                        patient.getId(),
                        doctor.getId()
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Patient has not granted active history access to this doctor"
                ));

        Page<Consultation> consultationPage =
                consultationRepository
                        .findByPatientProfileIdAndStatusOrderByStartedAtDesc(
                                patient.getId(),
                                ConsultationStatus.COMPLETED,
                                PageRequest.of(0, MAX_CONSULTATIONS)
                        );

        if (consultationPage.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No completed consultations are available for this patient"
            );
        }

        // Query returns newest first. Present the selected records
        // chronologically so later summarization can understand progression.
        List<Consultation> consultations =
                new ArrayList<>(consultationPage.getContent());

        Collections.reverse(consultations);

        List<PatientHistoryAiContext.SourceConsultation> sources =
                new ArrayList<>();

        for (Consultation consultation : consultations) {
            ConsultationAiContext context =
                    consultationContextBuilder
                            .buildForGrantedPatientHistory(
                                    doctorUserId,
                                    patient.getId(),
                                    consultation.getId()
                            );

            // Historical summaries must not present draft prescriptions
            // as issued prescriptions.
            context = removeNonFinalizedPrescription(context);

            ConsultationAiContext sanitized =
                    contextSanitizer.sanitize(context);

            String fingerprint =
                    contextFingerprint.calculate(sanitized);

            sources.add(
                    new PatientHistoryAiContext.SourceConsultation(
                            consultation.getId(),
                            fingerprint,
                            sanitized
                    )
            );
        }

        int totalCompleted = Math.toIntExact(
                consultationPage.getTotalElements()
        );

        boolean truncated = totalCompleted > sources.size();

        String aggregateFingerprint = calculateAggregateFingerprint(
                patient.getId(),
                doctor.getId(),
                totalCompleted,
                truncated,
                sources
        );

        PatientHistoryAiContext result = new PatientHistoryAiContext(
                patient.getId(),
                doctor.getId(),
                totalCompleted,
                truncated,
                aggregateFingerprint,
                sources
        );

        validateAggregateSize(result);

        return result;
    }

    private PatientProfile getAuthorizedPatient(UUID patientProfileId) {
        PatientProfile patient = patientProfileRepository
                .findById(patientProfileId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Patient not found"
                ));

        User patientUser = userRepository.findById(patient.getUserId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Patient not found"
                ));

        if (patientUser.getRole() != Role.PATIENT
                || !patientUser.isActive()
                || !patientUser.isEmailVerified()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Patient account is not eligible"
            );
        }

        return patient;
    }

    private DoctorProfile getAuthorizedDoctor(UUID doctorUserId) {
        User doctorUser = userRepository.findById(doctorUserId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Doctor account not found"
                ));

        if (doctorUser.getRole() != Role.DOCTOR
                || !doctorUser.isActive()
                || !doctorUser.isEmailVerified()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Doctor account is not eligible for history access"
            );
        }

        DoctorProfile doctor = doctorProfileRepository
                .findByUserId(doctorUserId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Doctor profile not found"
                ));

        if (doctor.getProfileStatus() != DoctorProfileStatus.APPROVED) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Doctor profile is not approved"
            );
        }

        return doctor;
    }

    private ConsultationAiContext removeNonFinalizedPrescription(
            ConsultationAiContext context
    ) {
        ConsultationAiContext.PrescriptionContext prescription =
                context.prescription();

        if (prescription == null
                || "FINALIZED".equals(prescription.status())) {
            return context;
        }

        return new ConsultationAiContext(
                context.consultationId(),
                context.patientProfileId(),
                context.doctorProfileId(),
                context.startedAt(),
                context.completedAt(),
                context.clinicalNote(),
                context.diagnoses(),
                context.vitals(),
                null,
                context.amendments()
        );
    }

    private String calculateAggregateFingerprint(
            UUID patientProfileId,
            UUID doctorProfileId,
            int totalCompleted,
            boolean truncated,
            List<PatientHistoryAiContext.SourceConsultation> sources
    ) {
        StringBuilder manifest = new StringBuilder()
                .append(patientProfileId)
                .append('|')
                .append(doctorProfileId)
                .append('|')
                .append(totalCompleted)
                .append('|')
                .append(truncated);

        for (PatientHistoryAiContext.SourceConsultation source : sources) {
            manifest.append('|')
                    .append(source.consultationId())
                    .append(':')
                    .append(source.sourceFingerprint());
        }

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(
                    digest.digest(
                            manifest.toString().getBytes(
                                    java.nio.charset.StandardCharsets.UTF_8
                            )
                    )
            );
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "SHA-256 algorithm is unavailable",
                    exception
            );
        }
    }

    private void validateAggregateSize(PatientHistoryAiContext context) {
        try {
            byte[] serialized = objectMapper.writeValueAsBytes(context);

            if (serialized.length > MAX_CONTEXT_BYTES) {
                throw new ResponseStatusException(
                        HttpStatus.CONTENT_TOO_LARGE,
                        "Patient history context exceeds the permitted size"
                );
            }
        } catch (JacksonException exception) {
            throw new IllegalStateException(
                    "Unable to validate patient history context size",
                    exception
            );
        }
    }
}