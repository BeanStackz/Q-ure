package com.beanstack.qure.ai.application;

import com.beanstack.qure.ai.config.AiTokenBudgetProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
@RequiredArgsConstructor
public class AiGenerationCostEstimator {

    private static final BigDecimal ONE_MILLION =
            BigDecimal.valueOf(1_000_000);

    private static final int COST_SCALE = 10;

    private final AiTokenBudgetProperties properties;

    public AiGenerationCost estimate(AiTokenUsage usage) {
        if (usage == null) {
            return null;
        }

        BigDecimal inputRate =
                properties.getInputCostPerMillionTokens();

        BigDecimal outputRate =
                properties.getOutputCostPerMillionTokens();

        if (inputRate == null || outputRate == null
                || (inputRate.signum() == 0 && outputRate.signum() == 0)) {
            return null;
        }

        BigDecimal inputCost = calculate(
                usage.promptTokens(), inputRate
        );

        BigDecimal outputCost = calculate(
                usage.completionTokens(), outputRate
        );

        if (inputCost == null || outputCost == null) {
            return null;
        }

        return new AiGenerationCost(
                inputCost,
                outputCost,
                inputCost.add(outputCost),
                properties.getCostCurrency()
        );
    }

    private BigDecimal calculate(Integer tokens, BigDecimal rate) {
        if (tokens == null) {
            return null;
        }

        return BigDecimal.valueOf(tokens)
                .multiply(rate)
                .divide(ONE_MILLION, COST_SCALE, RoundingMode.HALF_UP);
    }
}