package com.beanstack.qure.ai.application;

public class AiInputTokenBudgetExceededException extends RuntimeException {

    private final int estimatedTokens;
    private final int maximumTokens;

    public AiInputTokenBudgetExceededException(
            int estimatedTokens,
            int maximumTokens
    ) {
        super("Estimated AI input tokens exceed the configured budget");

        this.estimatedTokens = estimatedTokens;
        this.maximumTokens = maximumTokens;
    }

    public int getEstimatedTokens() {
        return estimatedTokens;
    }

    public int getMaximumTokens() {
        return maximumTokens;
    }
}