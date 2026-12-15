package com.beanstack.qure.ai.application;

import com.beanstack.qure.ai.api.dto.ConsultationSummaryContent;
import com.beanstack.qure.ai.patienthistory.PatientHistorySummaryContent;
import com.beanstack.qure.ai.patienthistory.PatientHistorySummaryDraft;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;

class AiTokenUsageDraftSerializationTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void tokenUsageIsNotSerializedFromEitherDraft() throws Exception {
        AiTokenUsage tokenUsage = new AiTokenUsage(10, 20, 30);

        ConsultationSummaryDraft consultationDraft =
                new ConsultationSummaryDraft(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        "fingerprint",
                        "prompt-version",
                        new ConsultationSummaryContent(
                                null, null, null, null, null,
                                null, null, null, null, null
                        ),
                        tokenUsage
                );

        PatientHistorySummaryDraft patientHistoryDraft =
                new PatientHistorySummaryDraft(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        "fingerprint",
                        "prompt-version",
                        new PatientHistorySummaryContent(
                                null, null, null, null, null,
                                null, null, null, null
                        ),
                        tokenUsage
                );

        assertFalse(objectMapper.writeValueAsString(consultationDraft)
                .contains("\"tokenUsage\""));
        assertFalse(objectMapper.writeValueAsString(patientHistoryDraft)
                .contains("\"tokenUsage\""));
    }
}
