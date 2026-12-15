package com.beanstack.qure.ai.application;

import com.beanstack.qure.ai.config.AiTokenBudgetProperties;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class AiGenerationCostEstimatorTest {

    @Test
    void estimatesInputAndOutputCosts() {
        AiGenerationCostEstimator estimator = estimator("2.00", "10.00");

        AiGenerationCost cost = estimator.estimate(
                new AiTokenUsage(250_000, 500_000, 750_000)
        );

        assertEquals(new BigDecimal("0.5000000000"), cost.inputCost());
        assertEquals(new BigDecimal("5.0000000000"), cost.outputCost());
        assertEquals(new BigDecimal("5.5000000000"), cost.totalCost());
    }

    @Test
    void supportsZeroInputRateWithConfiguredOutputRate() {
        AiGenerationCostEstimator estimator = estimator("0", "10.00");

        AiGenerationCost cost = estimator.estimate(
                new AiTokenUsage(250_000, 500_000, 750_000)
        );

        assertEquals(new BigDecimal("0E-10"), cost.inputCost());
        assertEquals(new BigDecimal("5.0000000000"), cost.outputCost());
    }

    @Test
    void returnsNullWhenBothRatesAreZero() {
        assertNull(estimator("0", "0").estimate(
                new AiTokenUsage(100, 50, 150)
        ));
    }

    @Test
    void returnsNullWhenUsageIsMissing() {
        assertNull(estimator("2.00", "10.00").estimate(null));
    }

    @Test
    void returnsNullWhenPromptTokensAreMissing() {
        assertNull(estimator("2.00", "10.00").estimate(
                new AiTokenUsage(null, 50, 50)
        ));
    }

    @Test
    void returnsNullWhenCompletionTokensAreMissing() {
        assertNull(estimator("2.00", "10.00").estimate(
                new AiTokenUsage(100, null, 100)
        ));
    }

    @Test
    void calculatesCostForLargeTokenCounts() {
        AiGenerationCost cost = estimator("1", "1").estimate(
                new AiTokenUsage(Integer.MAX_VALUE, Integer.MAX_VALUE, null)
        );

        assertEquals(new BigDecimal("2147.4836470000"), cost.inputCost());
        assertEquals(new BigDecimal("2147.4836470000"), cost.outputCost());
        assertEquals(new BigDecimal("4294.9672940000"), cost.totalCost());
    }

    @Test
    void roundsFractionalCostsToTenDecimalPlaces() {
        AiGenerationCost cost = estimator("0.00005", "0").estimate(
                new AiTokenUsage(1, 0, 1)
        );

        assertEquals(new BigDecimal("0.0000000001"), cost.inputCost());
    }

    private AiGenerationCostEstimator estimator(
            String inputRate,
            String outputRate
    ) {
        AiTokenBudgetProperties properties = new AiTokenBudgetProperties();
        properties.setInputCostPerMillionTokens(new BigDecimal(inputRate));
        properties.setOutputCostPerMillionTokens(new BigDecimal(outputRate));
        properties.setCostCurrency("USD");

        return new AiGenerationCostEstimator(properties);
    }
}
