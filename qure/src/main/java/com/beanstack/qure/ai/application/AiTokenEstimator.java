package com.beanstack.qure.ai.application;

import com.beanstack.qure.ai.config.AiTokenBudgetProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@Component
@RequiredArgsConstructor
public class AiTokenEstimator {

    private final AiTokenBudgetProperties properties;

    /**
     * Estimates tokens using UTF-8 byte length.
     *
     * This is a rough approximation, not an exact tokenizer calculation.
     */
    public int estimateTextTokens(String content) {

        if (content == null || content.isEmpty()) {
            return 0;
        }

        int byteLength =
                content.getBytes(StandardCharsets.UTF_8).length;

        return (byteLength + 2) / 3;
    }

    /**
     * Estimates dynamic input tokens plus reserved prompt overhead.
     */
    public int estimatePromptTokens(String dynamicContent) {
        int promptOverheadTokens = properties.getPromptOverheadTokens();
        if (promptOverheadTokens < 0) {
            throw new IllegalArgumentException(
                    "Prompt overhead token budget must not be negative"
            );
        }

        return Math.addExact(
                estimateTextTokens(dynamicContent),
                promptOverheadTokens
        );
    }

    public int requireWithinBudget(
            String content,
            int maximumTokens
    ) {
        if (maximumTokens <= 0) {
            throw new IllegalArgumentException(
                    "Maximum token budget must be positive"
            );
        }

        int estimatedTokens = estimatePromptTokens(content);

        if (estimatedTokens > maximumTokens) {
            throw new AiInputTokenBudgetExceededException(
                    estimatedTokens,
                    maximumTokens
            );
        }

        return estimatedTokens;
    }
}