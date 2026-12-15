package com.beanstack.qure.ai.application;

import com.beanstack.qure.ai.domain.AiGenerationStatus;
import com.beanstack.qure.ai.domain.AiReviewStatus;
import com.beanstack.qure.ai.domain.AiSummaryGeneration;
import com.beanstack.qure.ai.repository.AiSummaryGenerationRepository;
import com.beanstack.qure.ai.repository.AiSummarySourceRepository;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AiSummaryPersistenceCostTest {

    @Test
    void persistsTokenUsageCostAndCurrencyWithoutChangingStatuses() {
        AiSummaryGenerationRepository repository =
                mock(AiSummaryGenerationRepository.class);
        AiSummaryGeneration generation = generatingGeneration();
        UUID generationId = UUID.randomUUID();

        when(repository.findById(generationId))
                .thenReturn(Optional.of(generation));

        AiSummaryPersistenceService service = service(repository);
        AiTokenUsage usage = new AiTokenUsage(100, 50, 150);
        AiGenerationCost cost = cost(
                "0.12",
                "0.45",
                "0.57",
                "USD"
        );

        service.recordTokenUsage(generationId, usage, cost);

        assertEquals(100, generation.getPromptTokens());
        assertEquals(50, generation.getCompletionTokens());
        assertEquals(150, generation.getTotalTokens());
        assertEquals(new BigDecimal("0.12"), generation.getEstimatedInputCost());
        assertEquals(new BigDecimal("0.45"), generation.getEstimatedOutputCost());
        assertEquals(new BigDecimal("0.57"), generation.getEstimatedTotalCost());
        assertEquals("USD", generation.getCostCurrency());
        assertEquals(
                AiGenerationStatus.GENERATING,
                generation.getGenerationStatus()
        );
        assertEquals(AiReviewStatus.PENDING, generation.getReviewStatus());
        verify(repository).save(generation);
    }

    @Test
    void leavesCostFieldsNullWhenPricingIsMissing() {
        AiSummaryGenerationRepository repository =
                mock(AiSummaryGenerationRepository.class);
        AiSummaryGeneration generation = generatingGeneration();
        UUID generationId = UUID.randomUUID();

        when(repository.findById(generationId))
                .thenReturn(Optional.of(generation));

        service(repository).recordTokenUsage(
                generationId,
                new AiTokenUsage(100, 50, 150),
                null
        );

        assertNull(generation.getEstimatedInputCost());
        assertNull(generation.getEstimatedOutputCost());
        assertNull(generation.getEstimatedTotalCost());
        assertNull(generation.getCostCurrency());
        verify(repository).save(generation);
    }

    @Test
    void leavesTokenAndCostFieldsNullWhenUsageIsMissing() {
        AiSummaryGenerationRepository repository =
                mock(AiSummaryGenerationRepository.class);
        AiSummaryGeneration generation = generatingGeneration();
        AiGenerationCost cost = cost(
                "0.12",
                "0.45",
                "0.57",
                "USD"
        );

        service(repository).recordTokenUsage(
                UUID.randomUUID(),
                null,
                cost
        );

        assertNull(generation.getPromptTokens());
        assertNull(generation.getCompletionTokens());
        assertNull(generation.getTotalTokens());
        assertNull(generation.getEstimatedInputCost());
        assertNull(generation.getEstimatedOutputCost());
        assertNull(generation.getEstimatedTotalCost());
        assertNull(generation.getCostCurrency());
        verifyNoInteractions(repository);
    }

    private AiSummaryPersistenceService service(
            AiSummaryGenerationRepository repository
    ) {
        return new AiSummaryPersistenceService(
                repository,
                mock(AiSummarySourceRepository.class),
                new ObjectMapper()
        );
    }

    private AiSummaryGeneration generatingGeneration() {
        AiSummaryGeneration generation = new AiSummaryGeneration();
        generation.setGenerationStatus(AiGenerationStatus.GENERATING);
        generation.setReviewStatus(AiReviewStatus.PENDING);
        return generation;
    }

    private AiGenerationCost cost(
            String input,
            String output,
            String total,
            String currency
    ) {
        return new AiGenerationCost(
                new BigDecimal(input),
                new BigDecimal(output),
                new BigDecimal(total),
                currency
        );
    }
}
