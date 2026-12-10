package com.beanstack.qure.ai.application;

import com.beanstack.qure.ai.context.ConsultationAiContext;
import com.beanstack.qure.ai.context.ConsultationContextBuilder;
import com.beanstack.qure.ai.context.ConsultationContextFingerprint;
import com.beanstack.qure.ai.context.ClinicalContextSanitizer;
import com.beanstack.qure.ai.context.PatientHistoryAiContext;
import com.beanstack.qure.ai.context.PatientHistoryContextBuilder;
import com.beanstack.qure.ai.domain.AiSummaryGeneration;
import com.beanstack.qure.ai.domain.AiSummaryFreshnessStatus;
import com.beanstack.qure.ai.domain.AiSummaryType;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AiSummaryFreshnessService {

    private final ConsultationContextBuilder consultationContextBuilder;
    private final PatientHistoryContextBuilder patientHistoryContextBuilder;
    private final ClinicalContextSanitizer contextSanitizer;
    private final ConsultationContextFingerprint contextFingerprint;

    public AiSummaryFreshnessStatus check(
            AiSummaryGeneration generation,
            UUID doctorUserId
    ) {
        if (generation.getSummaryType() == AiSummaryType.CONSULTATION) {
            return checkConsultationSummary(generation, doctorUserId);
        }

        if (generation.getSummaryType() == AiSummaryType.PATIENT_HISTORY) {
            return checkPatientHistorySummary(generation, doctorUserId);
        }

        return AiSummaryFreshnessStatus.UNKNOWN;
    }

    private AiSummaryFreshnessStatus checkConsultationSummary(
            AiSummaryGeneration generation,
            UUID doctorUserId
    ) {
        try {
            ConsultationAiContext currentContext =
                    consultationContextBuilder.build(
                            doctorUserId,
                            generation.getConsultationId()
                    );

            ConsultationAiContext sanitized =
                    contextSanitizer.sanitize(currentContext);

            String currentFingerprint =
                    contextFingerprint.calculate(sanitized);

            return compareFingerprints(
                    generation.getSourceFingerprint(),
                    currentFingerprint
            );

        } catch (ResponseStatusException exception) {
            return mapAccessOrContextFailure(exception);
        }
    }

    private AiSummaryFreshnessStatus checkPatientHistorySummary(
            AiSummaryGeneration generation,
            UUID doctorUserId
    ) {
        try {
            PatientHistoryAiContext currentContext =
                    patientHistoryContextBuilder.build(
                            doctorUserId,
                            generation.getPatientProfileId()
                    );

            return compareFingerprints(
                    generation.getSourceFingerprint(),
                    currentContext.sourceFingerprint()
            );

        } catch (ResponseStatusException exception) {
            return mapAccessOrContextFailure(exception);
        }
    }

    private AiSummaryFreshnessStatus compareFingerprints(
            String storedFingerprint,
            String currentFingerprint
    ) {
        return Objects.equals(storedFingerprint, currentFingerprint)
                ? AiSummaryFreshnessStatus.CURRENT
                : AiSummaryFreshnessStatus.STALE;
    }

    private AiSummaryFreshnessStatus mapAccessOrContextFailure(
            ResponseStatusException exception
    ) {
        HttpStatus status = HttpStatus.valueOf(
                exception.getStatusCode().value()
        );

        if (status == HttpStatus.CONFLICT) {
            // The consultation/history is no longer available
            // in the state required by the original summary.
            return AiSummaryFreshnessStatus.STALE;
        }

        if (status == HttpStatus.FORBIDDEN
                || status == HttpStatus.NOT_FOUND
                || status == HttpStatus.CONTENT_TOO_LARGE) {
            // Do not disclose clinical data or consent state.
            // We cannot safely establish freshness.
            return AiSummaryFreshnessStatus.UNKNOWN;
        }

        throw exception;
    }
}