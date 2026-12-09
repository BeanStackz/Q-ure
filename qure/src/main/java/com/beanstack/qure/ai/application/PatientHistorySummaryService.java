package com.beanstack.qure.ai.application;

import com.beanstack.qure.ai.patienthistory.PatientHistoryModelInput;
import com.beanstack.qure.ai.patienthistory.PatientHistoryModelInputMapper;
import com.beanstack.qure.ai.patienthistory.PatientHistorySummaryContent;
import com.beanstack.qure.ai.patienthistory.PatientHistorySummaryDraft;
import com.beanstack.qure.ai.patienthistory.PatientHistorySummaryPrompt;
import com.beanstack.qure.ai.patienthistory.PatientHistorySummaryValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;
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

            PatientHistorySummaryContent content = chatClient.prompt()
                    .system(PatientHistorySummaryPrompt.systemPrompt())
                    .user(user -> user
                            .text(PatientHistorySummaryPrompt.userPrompt())
                            .param("clinicalData", clinicalData)
                    )
                    .call()
                    .entity(
                            PatientHistorySummaryContent.class,
                            spec -> spec.validateSchema()
                    );

            validator.validate(content);
            persistenceService.markGenerated(generationId, content);

            return new PatientHistorySummaryDraft(
                    generationId,
                    patientProfileId,
                    prepared.context().sourceFingerprint(),
                    PatientHistorySummaryPrompt.PROMPT_VERSION,
                    content
            );

        } catch (Exception exception) {
            try {
                persistenceService.markFailed(
                        generationId,
                        "PATIENT_HISTORY_SUMMARY_GENERATION_FAILED"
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
