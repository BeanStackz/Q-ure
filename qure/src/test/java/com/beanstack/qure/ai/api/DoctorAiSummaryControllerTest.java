package com.beanstack.qure.ai.api;

import com.beanstack.qure.ai.api.dto.AiSummaryGenerationResponse;
import com.beanstack.qure.ai.application.AiSummaryQueryService;
import com.beanstack.qure.ai.application.AiSummaryReviewService;
import com.beanstack.qure.ai.application.ConsultationSummaryService;
import com.beanstack.qure.ai.domain.AiGenerationStatus;
import com.beanstack.qure.ai.domain.AiSummaryFreshnessStatus;
import com.beanstack.qure.ai.domain.AiSummaryType;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DoctorAiSummaryControllerTest {

    @Test
    void wrapsLatestSummaryInStandardApiResponse() {
        UUID doctorUserId = UUID.randomUUID();
        UUID consultationId = UUID.randomUUID();
        UUID generationId = UUID.randomUUID();

        AiSummaryGenerationResponse summary =
                new AiSummaryGenerationResponse(
                        generationId,
                        AiSummaryType.CONSULTATION,
                        consultationId,
                        AiGenerationStatus.FAILED,
                        null,
                        null,
                        "GENERATION_LEASE_EXPIRED",
                        "test-model",
                        "test-prompt",
                        Instant.parse("2026-01-01T10:00:00Z"),
                        Instant.parse("2026-01-01T10:05:00Z"),
                        List.of(),
                        AiSummaryFreshnessStatus.NOT_APPLICABLE,
                        null
                );
        AiSummaryQueryService queryService =
                mock(AiSummaryQueryService.class);
        when(queryService.getLatestConsultationSummary(
                doctorUserId,
                consultationId
        )).thenReturn(summary);

        Authentication authentication = mock(Authentication.class);
        when(authentication.getName()).thenReturn(doctorUserId.toString());

        DoctorAiSummaryController controller =
                new DoctorAiSummaryController(
                        mock(ConsultationSummaryService.class),
                        queryService,
                        mock(AiSummaryReviewService.class)
                );

        var response = controller.getLatestSummary(
                consultationId,
                authentication
        );

        assertTrue(response.success());
        assertEquals(summary, response.data());
    }
}
