package com.beanstack.qure.ai.application;

public record AiTokenUsage(
        Integer promptTokens,
        Integer completionTokens,
        Integer totalTokens
) {
}