package com.beanstack.qure.ai.application;

import com.beanstack.qure.ai.context.PatientHistoryAiContext;
import com.beanstack.qure.ai.context.PatientHistoryContextBuilder;
import com.beanstack.qure.ai.patienthistory.PatientHistorySummaryPrompt;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PatientHistorySummaryPreparationService {

    private final PatientHistoryContextBuilder contextBuilder;
    private final AiSummaryPersistenceService persistenceService;

    @Transactional
    public PreparedPatientHistorySummary prepare(
            UUID doctorUserId,
            UUID patientProfileId
    ) {
        PatientHistoryAiContext context =
                contextBuilder.build(doctorUserId, patientProfileId);

        UUID generationId =
                persistenceService.createPendingPatientHistorySummary(
                        context,
                        doctorUserId,
                        PatientHistorySummaryPrompt.PROMPT_VERSION
                );

        return new PreparedPatientHistorySummary(
                generationId,
                context
        );
    }

    public record PreparedPatientHistorySummary(
            UUID generationId,
            PatientHistoryAiContext context
    ) {}
}
