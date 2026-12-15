package com.beanstack.qure.ai.application;

import com.beanstack.qure.ai.domain.AiGenerationStatus;
import com.beanstack.qure.ai.domain.AiReviewStatus;
import com.beanstack.qure.ai.domain.AiSummaryGeneration;
import com.beanstack.qure.ai.repository.AiSummaryGenerationRepository;
import com.beanstack.qure.ai.repository.AiSummarySourceRepository;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AiSummaryDraftReviewTest {

    @Test
    void generatedSummaryRemainsPendingDoctorReview() {
        AiSummaryGenerationRepository generationRepository =
                mock(AiSummaryGenerationRepository.class);
        AiSummarySourceRepository sourceRepository =
                mock(AiSummarySourceRepository.class);
        AiSummaryGeneration generation = new AiSummaryGeneration();
        generation.setGenerationStatus(AiGenerationStatus.GENERATING);
        UUID generationId = UUID.randomUUID();

        when(generationRepository.findById(generationId))
                .thenReturn(Optional.of(generation));

        AiSummaryPersistenceService service =
                new AiSummaryPersistenceService(
                        generationRepository,
                        sourceRepository,
                        new ObjectMapper()
                );

        service.markGenerated(
                generationId,
                Map.of("summary", "Draft for doctor review")
        );

        assertEquals(
                AiGenerationStatus.GENERATED,
                generation.getGenerationStatus()
        );
        assertEquals(AiReviewStatus.PENDING, generation.getReviewStatus());
        assertNotNull(generation.getSummaryContent());
        verify(generationRepository).save(generation);
        verifyNoInteractions(sourceRepository);
    }
}
