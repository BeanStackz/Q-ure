package com.beanstack.qure.ai.application;

import com.beanstack.qure.ai.api.dto.ConsultationSummaryContent;
import com.beanstack.qure.ai.config.AiTokenBudgetProperties;
import com.beanstack.qure.ai.context.ClinicalContextSanitizer;
import com.beanstack.qure.ai.context.ConsultationAiContext;
import com.beanstack.qure.ai.context.ConsultationContextBuilder;
import com.beanstack.qure.ai.context.ConsultationContextFingerprint;
import com.beanstack.qure.ai.prompt.ConsultationSummaryPrompt;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ConsultationSummaryService {

    private final ChatClient chatClient;
    private final ConsultationContextBuilder contextBuilder;
    private final ClinicalContextSanitizer contextSanitizer;
    private final ConsultationContextFingerprint fingerprint;
    private final ConsultationSummaryPrompt summaryPrompt;
    private final AiSummaryPersistenceService persistenceService;
    private final ConsultationSummaryValidator summaryValidator;
    private final AiModelFailureClassifier failureClassifier;
    private final AiTokenEstimator tokenEstimator;
    private final AiTokenBudgetProperties tokenBudgetProperties;
    private final AiTokenUsageExtractor tokenUsageExtractor;
    private final AiTokenUsageMetrics aiTokenUsageMetrics;
    private final AiGenerationCostEstimator costEstimator;
    private final AiSafeLogger aiSafeLogger;

    public ConsultationSummaryDraft generate(
            UUID doctorUserId,
            UUID consultationId
    ) {

        // 1. Build authorized context.
        ConsultationAiContext context =
                contextBuilder.build(doctorUserId, consultationId);

        // 2. Sanitize the context before model use.
        ConsultationAiContext sanitizedContext =
                contextSanitizer.sanitize(context);

        // 3. Calculate fingerprint from the exact sanitized source.
        String sourceFingerprint =
                fingerprint.calculate(sanitizedContext);

        // 4. Create a persisted generation record.
        UUID generationId =
                persistenceService.createPendingConsultationSummary(
                        consultationId,
                        sanitizedContext.patientProfileId(),
                        sanitizedContext.doctorProfileId(),
                        doctorUserId,
                        sourceFingerprint,
                        ConsultationSummaryPrompt.PROMPT_VERSION
                );

        // 5. Mark the generation as in progress.
        persistenceService.markGenerating(generationId);
        long startedAt = System.nanoTime();
        aiSafeLogger.generationStarted("CONSULTATION");

        ConsultationSummaryContent content;
        AiTokenUsage tokenUsage;

        try {
            // 6. Convert authorized context into model-facing input.
            String userMessage =
                    summaryPrompt.createUserMessage(
                            summaryPrompt.toModelInput(sanitizedContext)
                    );

            // Enforce the input-token budget before calling Azure.
            tokenEstimator.requireWithinBudget(
                    userMessage,
                    tokenBudgetProperties.getConsultationMaxInputTokens()
            );

            // 7. Call Azure outside a database transaction.
            var aiResponse = chatClient.prompt()
                    .system(summaryPrompt.systemPrompt())
                    .user(userMessage)
                    .options(
                            OpenAiChatOptions.builder()
                                    .maxCompletionTokens(
                                            tokenBudgetProperties
                                                    .getConsultationMaxOutputTokens()
                                    )
                    )
                    .call()
                    .responseEntity(ConsultationSummaryContent.class);

            content = aiResponse.entity();
            tokenUsage =
                    tokenUsageExtractor.extract(aiResponse.response());
            AiGenerationCost estimatedCost =
                    costEstimator.estimate(tokenUsage);

            persistenceService.recordTokenUsage(
                    generationId,
                    tokenUsage,
                    estimatedCost
            );
            aiTokenUsageMetrics.record("CONSULTATION", tokenUsage);
            aiTokenUsageMetrics.recordCost("CONSULTATION", estimatedCost);

            // 8. Validate the returned structured response.
            summaryValidator.validate(content);

        } catch (AiInputTokenBudgetExceededException exception) {

            aiSafeLogger.generationFailed(
                    "CONSULTATION",
                    "INPUT_TOKEN_BUDGET_EXCEEDED"
            );
            markFailedSafely(
                    generationId,
                    "INPUT_TOKEN_BUDGET_EXCEEDED",
                    exception
            );

            throw new AiSummaryFailureException(
                    "INPUT_TOKEN_BUDGET_EXCEEDED"
            );

        } catch (IllegalArgumentException exception) {

            aiSafeLogger.generationFailed(
                    "CONSULTATION",
                    "OUTPUT_VALIDATION_FAILED"
            );
            markFailedSafely(
                    generationId,
                    "OUTPUT_VALIDATION_FAILED",
                    exception
            );

            throw new AiSummaryFailureException(
                    "OUTPUT_VALIDATION_FAILED"
            );

        } catch (Exception exception) {

            String errorCode = failureClassifier.classify(exception);
            aiSafeLogger.generationFailed(
                    "CONSULTATION",
                    errorCode
            );

            markFailedSafely(
                    generationId,
                    errorCode,
                    exception
            );

            throw new AiSummaryFailureException(errorCode);
        }

        // 9. Persist the generated content as a reviewable draft.
        try {
            persistenceService.markGenerated(generationId, content);
        } catch (Exception exception) {
            aiSafeLogger.generationPersistenceFailed(
                    "CONSULTATION",
                    exception
            );
            aiSafeLogger.generationFailed(
                    "CONSULTATION",
                    "SUMMARY_PERSISTENCE_FAILED"
            );

            try {
                persistenceService.markFailed(
                        generationId,
                        "SUMMARY_PERSISTENCE_FAILED"
                );
            } catch (Exception persistenceException) {
                exception.addSuppressed(persistenceException);
                aiSafeLogger.generationPersistenceFailed(
                        "CONSULTATION",
                        persistenceException
                );
                aiSafeLogger.generationFailed(
                        "CONSULTATION",
                        "GENERATION_STATE_UPDATE_FAILED"
                );
            }

            throw new AiSummaryFailureException(
                    "SUMMARY_PERSISTENCE_FAILED"
            );
        }

        aiSafeLogger.generationCompleted(
                "CONSULTATION",
                (System.nanoTime() - startedAt) / 1_000_000
        );

        return new ConsultationSummaryDraft(
                generationId,
                consultationId,
                sourceFingerprint,
                ConsultationSummaryPrompt.PROMPT_VERSION,
                content,
                tokenUsage
        );
    }

    private void markFailedSafely(
            UUID generationId,
            String errorCode,
            Exception generationException
    ) {
        try {
            persistenceService.markFailed(generationId, errorCode);
        } catch (Exception persistenceException) {
            generationException.addSuppressed(persistenceException);
            aiSafeLogger.generationPersistenceFailed(
                    "CONSULTATION",
                    persistenceException
            );
            aiSafeLogger.generationFailed(
                    "CONSULTATION",
                    "GENERATION_STATE_UPDATE_FAILED"
            );
        }
    }
}