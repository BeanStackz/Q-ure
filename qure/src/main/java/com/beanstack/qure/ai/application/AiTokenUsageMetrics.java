package com.beanstack.qure.ai.application;

import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AiTokenUsageMetrics {

    private final MeterRegistry meterRegistry;

    public void record(String summaryType, AiTokenUsage usage) {
        if (usage == null) {
            meterRegistry.counter(
                    "qure.ai.token.usage.missing",
                    "summary_type", summaryType
            ).increment();

            return;
        }

        recordToken(summaryType, "prompt", usage.promptTokens());
        recordToken(summaryType, "completion", usage.completionTokens());
        recordToken(summaryType, "total", usage.totalTokens());
    }

    public void recordCost(String summaryType, AiGenerationCost cost) {
        if (cost == null) {
            return;
        }

        meterRegistry.counter(
                "qure.ai.estimated.cost",
                "summary_type", summaryType,
                "currency", cost.currency()
        ).increment(cost.totalCost().doubleValue());
    }

    private void recordToken(
            String summaryType,
            String tokenType,
            Integer value
    ) {
        if (value == null) {
            return;
        }

        meterRegistry.counter(
                "qure.ai.tokens",
                "summary_type", summaryType,
                "token_type", tokenType
        ).increment(value);
    }
}