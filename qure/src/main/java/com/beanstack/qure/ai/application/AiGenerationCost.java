package com.beanstack.qure.ai.application;

import java.math.BigDecimal;

public record AiGenerationCost(
        BigDecimal inputCost,
        BigDecimal outputCost,
        BigDecimal totalCost,
        String currency
) {
}