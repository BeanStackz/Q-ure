package com.beanstack.qure.ai.application;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AiTokenUsageMetricsTest {

    @Test
    void accumulatesEstimatedCostBySummaryTypeAndCurrency() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        AiTokenUsageMetrics metrics = new AiTokenUsageMetrics(registry);

        metrics.recordCost(
                "CONSULTATION",
                new AiGenerationCost(
                        new BigDecimal("0.07"),
                        new BigDecimal("0.05"),
                        new BigDecimal("0.12"),
                        "USD"
                )
        );
        metrics.recordCost(
                "CONSULTATION",
                new AiGenerationCost(
                        new BigDecimal("0.03"),
                        new BigDecimal("0.05"),
                        new BigDecimal("0.08"),
                        "USD"
                )
        );

        double recordedCost = registry.get("qure.ai.estimated.cost")
                .tag("summary_type", "CONSULTATION")
                .tag("currency", "USD")
                .counter()
                .count();

        assertEquals(0.20, recordedCost, 0.000000000001);
    }
}
