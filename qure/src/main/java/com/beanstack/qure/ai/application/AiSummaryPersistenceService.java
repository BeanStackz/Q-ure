package com.beanstack.qure.ai.application;

import com.beanstack.qure.ai.context.PatientHistoryAiContext;
import com.beanstack.qure.ai.domain.*;
import com.beanstack.qure.ai.repository.AiSummaryGenerationRepository;
import com.beanstack.qure.ai.repository.AiSummarySourceRepository;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AiSummaryPersistenceService {

    private final AiSummaryGenerationRepository generationRepository;
    private final AiSummarySourceRepository sourceRepository;
    private final ObjectMapper objectMapper;

    @Value("${app.ai.model-name:gpt-5.4-mini}")
    private String modelName;
    @Value("${app.ai.generation.lease-duration:PT5M}")
    private Duration generationLeaseDuration;

    @Transactional
    public UUID createPendingConsultationSummary(
            UUID consultationId,
            UUID patientProfileId,
            UUID doctorProfileId,
            UUID doctorUserId,
            String sourceFingerprint,
            String promptVersion
    ) {
        Instant now = Instant.now();

        AiSummaryGeneration generation = new AiSummaryGeneration();

        generation.setId(UUID.randomUUID());
        generation.setSummaryType(AiSummaryType.CONSULTATION);
        generation.setConsultationId(consultationId);
        generation.setPatientProfileId(patientProfileId);
        generation.setDoctorProfileId(doctorProfileId);
        generation.setGeneratedByUserId(doctorUserId);
        generation.setModelName(modelName);
        generation.setPromptVersion(promptVersion);
        generation.setSourceFingerprint(sourceFingerprint);
        generation.setGenerationStatus(AiGenerationStatus.PENDING);
        generation.setReviewStatus(null);
        generation.setCreatedAt(now);

        generationRepository.save(generation);

        AiSummarySource source = new AiSummarySource();

        source.setId(UUID.randomUUID());
        source.setSummaryGenerationId(generation.getId());
        source.setConsultationId(consultationId);
        source.setSourceFingerprint(sourceFingerprint);
        source.setCapturedAt(now);

        sourceRepository.save(source);

        return generation.getId();
    }

    @Transactional
    public void markGenerating(UUID generationId) {
        AiSummaryGeneration generation = getGeneration(generationId);

        if (generation.getGenerationStatus() != AiGenerationStatus.PENDING) {
            throw new IllegalStateException(
                    "Only pending AI summaries can enter generating state"
            );
        }

        Instant now = Instant.now();

        generation.setGenerationStatus(AiGenerationStatus.GENERATING);
        generation.setGenerationStartedAt(now);
        generation.setLeaseExpiresAt(now.plus(generationLeaseDuration));

        generationRepository.save(generation);
    }

    @Transactional
    public void markGenerated(
            UUID generationId,
            Object summaryContent
    ) {
        AiSummaryGeneration generation = getGeneration(generationId);

        if (generation.getGenerationStatus() != AiGenerationStatus.GENERATING) {
            throw new IllegalStateException(
                    "Only generating AI summaries can be completed"
            );
        }

        JsonNode content = objectMapper.valueToTree(summaryContent);

        generation.setSummaryContent(content);
        generation.setGenerationStatus(AiGenerationStatus.GENERATED);

        // Every generated summary requires explicit doctor review.
        generation.setReviewStatus(AiReviewStatus.PENDING);

        generation.setCompletedAt(Instant.now());
        generation.setLeaseExpiresAt(null);
        generation.setErrorCode(null);

        generationRepository.save(generation);
    }

    @Transactional
    public void markFailed(UUID generationId, String errorCode) {
        AiSummaryGeneration generation = getGeneration(generationId);

        if (generation.getGenerationStatus() == AiGenerationStatus.GENERATED) {
            throw new IllegalStateException(
                    "A generated summary cannot be marked as failed"
            );
        }

        generation.setGenerationStatus(AiGenerationStatus.FAILED);
        generation.setReviewStatus(null);
        generation.setErrorCode(errorCode);
        generation.setCompletedAt(Instant.now());
        generation.setLeaseExpiresAt(null);

        generationRepository.save(generation);
    }

    private AiSummaryGeneration getGeneration(UUID generationId) {
        return generationRepository.findById(generationId)
                .orElseThrow(() -> new IllegalStateException(
                        "AI summary generation not found"
                ));
    }
    @Transactional
    public UUID createPendingPatientHistorySummary(
            PatientHistoryAiContext context,
            UUID doctorUserId,
            String promptVersion
    ) {
        Instant now = Instant.now();

        AiSummaryGeneration generation = new AiSummaryGeneration();

        generation.setId(UUID.randomUUID());
        generation.setSummaryType(AiSummaryType.PATIENT_HISTORY);
        generation.setConsultationId(null);
        generation.setPatientProfileId(context.patientProfileId());
        generation.setDoctorProfileId(context.doctorProfileId());
        generation.setGeneratedByUserId(doctorUserId);
        generation.setModelName(modelName);
        generation.setPromptVersion(promptVersion);
        generation.setSourceFingerprint(context.sourceFingerprint());
        generation.setGenerationStatus(AiGenerationStatus.PENDING);
        generation.setReviewStatus(null);
        generation.setCreatedAt(now);

        generationRepository.save(generation);

        List<AiSummarySource> sources = context.sources().stream()
                .map(source -> {
                    AiSummarySource entity = new AiSummarySource();

                    entity.setId(UUID.randomUUID());
                    entity.setSummaryGenerationId(generation.getId());
                    entity.setConsultationId(source.consultationId());
                    entity.setSourceFingerprint(source.sourceFingerprint());
                    entity.setCapturedAt(now);

                    return entity;
                })
                .toList();

        sourceRepository.saveAll(sources);

        return generation.getId();
    }

    @Transactional
    public void recordTokenUsage(
            UUID generationId,
            AiTokenUsage usage,
            AiGenerationCost cost
    ) {
        if (usage == null) {
            return;
        }

        AiSummaryGeneration generation = generationRepository.findById(generationId)
                .orElseThrow(() ->
                        new IllegalStateException("AI summary generation not found"));

        generation.recordTokenUsage(usage);
        generation.recordEstimatedCost(cost);
        generationRepository.save(generation);
    }
}