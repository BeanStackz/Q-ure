package com.beanstack.qure.ai.application;

import com.beanstack.qure.ai.config.AiTokenBudgetProperties;
import com.beanstack.qure.ai.patienthistory.PatientHistoryModelInput;
import com.beanstack.qure.ai.patienthistory.PatientHistoryModelInputMapper;
import com.beanstack.qure.ai.patienthistory.PatientHistorySummaryContent;
import com.beanstack.qure.ai.patienthistory.PatientHistorySummaryDraft;
import com.beanstack.qure.ai.patienthistory.PatientHistorySummaryPrompt;
import com.beanstack.qure.ai.patienthistory.PatientHistorySummaryValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PatientHistorySummaryService {

    private final ChatClient chatClient;
    private final ObjectMapper objectMapper;

    private final PatientHistorySummaryPreparationService preparationService;
    private final PatientHistoryModelInputMapper inputMapper;
    private final PatientHistorySummaryValidator validator;
    private final AiSummaryPersistenceService persistenceService;
    private final AiModelFailureClassifier failureClassifier;
    private final AiTokenEstimator tokenEstimator;
    private final AiTokenBudgetProperties tokenBudgetProperties;
    private final AiTokenUsageExtractor tokenUsageExtractor;
    private final AiTokenUsageMetrics aiTokenUsageMetrics;
    private final AiGenerationCostEstimator costEstimator;

    public PatientHistorySummaryDraft generate(
            UUID doctorUserId,
            UUID patientProfileId
    ) {
        var prepared = preparationService.prepare(
                doctorUserId,
                patientProfileId
        );

        UUID generationId = prepared.generationId();

        try {
            persistenceService.markGenerating(generationId);

            PatientHistoryModelInput modelInput =
                    inputMapper.map(prepared.context());

            String clinicalData =
                    objectMapper.writeValueAsString(modelInput);

            // Enforce the input-token budget before calling Azure.
            tokenEstimator.requireWithinBudget(
                    clinicalData,
                    tokenBudgetProperties.getPatientHistoryMaxInputTokens()
            );

            var aiResponse = chatClient.prompt()
                    .system(PatientHistorySummaryPrompt.systemPrompt())
                    .user(user -> user
                            .text(PatientHistorySummaryPrompt.userPrompt())
                            .param("clinicalData", clinicalData)
                    )
                    .options(
                            OpenAiChatOptions.builder()
                                    .maxCompletionTokens(
                                            tokenBudgetProperties
                                                    .getPatientHistoryMaxOutputTokens()
                                    )
                    )
                    .call()
                    .responseEntity(PatientHistorySummaryContent.class);

            PatientHistorySummaryContent content = aiResponse.entity();
            AiTokenUsage tokenUsage =
                    tokenUsageExtractor.extract(aiResponse.response());
            AiGenerationCost estimatedCost =
                    costEstimator.estimate(tokenUsage);

            persistenceService.recordTokenUsage(
                    generationId,
                    tokenUsage,
                    estimatedCost
            );
            aiTokenUsageMetrics.record("PATIENT_HISTORY", tokenUsage);
            aiTokenUsageMetrics.recordCost(
                    "PATIENT_HISTORY",
                    estimatedCost
            );

            validator.validate(content);
            persistenceService.markGenerated(generationId, content);

            return new PatientHistorySummaryDraft(
                    generationId,
                    patientProfileId,
                    prepared.context().sourceFingerprint(),
                    PatientHistorySummaryPrompt.PROMPT_VERSION,
                    content,
                    tokenUsage
            );

        } catch (AiInputTokenBudgetExceededException exception) {

            try {
                persistenceService.markFailed(
                        generationId,
                        "INPUT_TOKEN_BUDGET_EXCEEDED"
                );
            } catch (Exception persistenceException) {
                exception.addSuppressed(persistenceException);
            }

            throw new ResponseStatusException(
                    HttpStatus.CONTENT_TOO_LARGE,
                    "Patient history exceeds the permitted AI token budget"
            );

        } catch (Exception exception) {
            String errorCode = failureClassifier.classify(exception);

            try {
                persistenceService.markFailed(
                        generationId,
                        errorCode
                );
            } catch (Exception persistenceException) {
                exception.addSuppressed(persistenceException);
            }

            throw new IllegalStateException(
                    "Patient history summary generation failed",
                    exception
            );
        }
    }
}
