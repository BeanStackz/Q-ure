package com.beanstack.qure.ai.application;

import com.beanstack.qure.ai.config.AiTokenBudgetProperties;
import com.beanstack.qure.ai.context.ClinicalContextSanitizer;
import com.beanstack.qure.ai.context.ConsultationAiContext;
import com.beanstack.qure.ai.context.ConsultationContextBuilder;
import com.beanstack.qure.ai.context.ConsultationContextFingerprint;
import com.beanstack.qure.ai.context.PatientHistoryAiContext;
import com.beanstack.qure.ai.patienthistory.PatientHistoryModelInputMapper;
import com.beanstack.qure.ai.patienthistory.PatientHistorySummaryValidator;
import com.beanstack.qure.ai.prompt.ConsultationSummaryPrompt;
import com.beanstack.qure.ai.application.PatientHistorySummaryPreparationService.PreparedPatientHistorySummary;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AiSummaryTokenBudgetWorkflowTest {

    @Test
    void consultationOverBudgetMarksGenerationFailedWithoutCallingModel() {
        UUID doctorUserId = UUID.randomUUID();
        UUID consultationId = UUID.randomUUID();
        UUID patientProfileId = UUID.randomUUID();
        UUID doctorProfileId = UUID.randomUUID();
        UUID generationId = UUID.randomUUID();
        var context = new ConsultationAiContext(
                consultationId,
                patientProfileId,
                doctorProfileId,
                null,
                null,
                null,
                List.of(),
                null,
                null,
                List.of()
        );
        var properties = tokenBudgetProperties();
        ChatClient chatClient = mock(ChatClient.class);
        ConsultationContextBuilder contextBuilder =
                mock(ConsultationContextBuilder.class);
        ClinicalContextSanitizer contextSanitizer =
                mock(ClinicalContextSanitizer.class);
        ConsultationContextFingerprint fingerprint =
                mock(ConsultationContextFingerprint.class);
        ConsultationSummaryPrompt summaryPrompt =
                mock(ConsultationSummaryPrompt.class);
        AiSummaryPersistenceService persistenceService =
                mock(AiSummaryPersistenceService.class);

        when(contextBuilder.build(doctorUserId, consultationId))
                .thenReturn(context);
        when(contextSanitizer.sanitize(context)).thenReturn(context);
        when(fingerprint.calculate(context)).thenReturn("fingerprint");
        when(persistenceService.createPendingConsultationSummary(
                consultationId,
                patientProfileId,
                doctorProfileId,
                doctorUserId,
                "fingerprint",
                ConsultationSummaryPrompt.PROMPT_VERSION
        )).thenReturn(generationId);
        when(summaryPrompt.toModelInput(context)).thenReturn(null);
        when(summaryPrompt.createUserMessage(isNull()))
                .thenReturn("input exceeds the configured budget");

        var service = new ConsultationSummaryService(
                chatClient,
                contextBuilder,
                contextSanitizer,
                fingerprint,
                summaryPrompt,
                persistenceService,
                mock(ConsultationSummaryValidator.class),
                mock(AiModelFailureClassifier.class),
                new AiTokenEstimator(properties),
                properties,
                mock(AiTokenUsageExtractor.class),
                mock(AiTokenUsageMetrics.class),
                mock(AiGenerationCostEstimator.class),
                mock(AiSafeLogger.class)
        );

        AiSummaryFailureException exception = assertThrows(
                AiSummaryFailureException.class,
                () -> service.generate(doctorUserId, consultationId)
        );

        assertEquals("INPUT_TOKEN_BUDGET_EXCEEDED", exception.errorCode());
        assertEquals(HttpStatus.CONTENT_TOO_LARGE, exception.status());
        verify(persistenceService).markFailed(
                generationId,
                "INPUT_TOKEN_BUDGET_EXCEEDED"
        );
        verifyNoInteractions(chatClient);
    }

    @Test
    void patientHistoryOverBudgetMarksGenerationFailedWithoutCallingModel()
            throws Exception {
        UUID doctorUserId = UUID.randomUUID();
        UUID patientProfileId = UUID.randomUUID();
        UUID doctorProfileId = UUID.randomUUID();
        UUID generationId = UUID.randomUUID();
        var context = new PatientHistoryAiContext(
                patientProfileId,
                doctorProfileId,
                0,
                false,
                "fingerprint",
                List.of()
        );
        var properties = tokenBudgetProperties();
        ChatClient chatClient = mock(ChatClient.class);
        PatientHistorySummaryPreparationService preparationService =
                mock(PatientHistorySummaryPreparationService.class);
        PatientHistoryModelInputMapper inputMapper =
                mock(PatientHistoryModelInputMapper.class);
        AiSummaryPersistenceService persistenceService =
                mock(AiSummaryPersistenceService.class);

        when(preparationService.prepare(doctorUserId, patientProfileId))
                .thenReturn(new PreparedPatientHistorySummary(generationId, context));
        when(inputMapper.map(context)).thenReturn(null);

        var service = new PatientHistorySummaryService(
                chatClient,
                new ObjectMapper(),
                preparationService,
                inputMapper,
                mock(PatientHistorySummaryValidator.class),
                persistenceService,
                mock(AiModelFailureClassifier.class),
                new AiTokenEstimator(properties),
                properties,
                mock(AiTokenUsageExtractor.class),
                mock(AiTokenUsageMetrics.class),
                mock(AiGenerationCostEstimator.class),
                mock(AiSafeLogger.class)
        );

        AiSummaryFailureException exception = assertThrows(
                AiSummaryFailureException.class,
                () -> service.generate(doctorUserId, patientProfileId)
        );

        assertEquals("INPUT_TOKEN_BUDGET_EXCEEDED", exception.errorCode());
        assertEquals(HttpStatus.CONTENT_TOO_LARGE, exception.status());
        verify(persistenceService).markFailed(
                generationId,
                "INPUT_TOKEN_BUDGET_EXCEEDED"
        );
        verifyNoInteractions(chatClient);
    }

    private AiTokenBudgetProperties tokenBudgetProperties() {
        AiTokenBudgetProperties properties = new AiTokenBudgetProperties();
        properties.setPromptOverheadTokens(0);
        properties.setConsultationMaxInputTokens(1);
        properties.setPatientHistoryMaxInputTokens(1);
        return properties;
    }
}
