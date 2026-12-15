package com.beanstack.qure.ai.application;

import com.beanstack.qure.ai.config.AiTokenBudgetProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AiTokenEstimatorTest {

    private AiTokenEstimator estimator;

    @BeforeEach
    void setUp() {
        AiTokenBudgetProperties properties =
                new AiTokenBudgetProperties();

        estimator = new AiTokenEstimator(properties);
    }

    @Test
    void shouldReturnZeroForNullContent() {
        assertEquals(0, estimator.estimateTextTokens(null));
    }

    @Test
    void shouldReturnZeroForEmptyContent() {
        assertEquals(0, estimator.estimateTextTokens(""));
    }

    @Test
    void shouldEstimateAsciiContent() {
        assertEquals(
                4,
                estimator.estimateTextTokens("1234567890")
        );
    }

    @Test
    void shouldIncludePromptOverhead() {
        assertEquals(
                1204,
                estimator.estimatePromptTokens("1234567890")
        );
    }

    @Test
    void shouldAllowInputWithinBudget() {
        assertEquals(
                1204,
                estimator.requireWithinBudget("1234567890", 1204)
        );
    }

    @Test
    void shouldRejectInputExceedingBudget() {
        AiInputTokenBudgetExceededException exception =
                assertThrows(
                        AiInputTokenBudgetExceededException.class,
                        () -> estimator.requireWithinBudget(
                                "1234567890",
                                1203
                        )
                );

        assertEquals(1204, exception.getEstimatedTokens());
        assertEquals(1203, exception.getMaximumTokens());
    }

    @Test
    void shouldRejectNonPositiveBudget() {
        assertThrows(
                IllegalArgumentException.class,
                () -> estimator.requireWithinBudget("test", 0)
        );
    }

    @Test
    void shouldRejectNegativePromptOverhead() {
        AiTokenBudgetProperties properties =
                new AiTokenBudgetProperties();
        properties.setPromptOverheadTokens(-1);
        AiTokenEstimator invalidEstimator = new AiTokenEstimator(properties);

        assertThrows(
                IllegalArgumentException.class,
                () -> invalidEstimator.estimatePromptTokens("test")
        );
    }

    @Test
    void shouldHandleUnicodeContent() {
        int estimated = estimator.estimateTextTokens("患者の診療記録");

        assertTrue(estimated > 0);
    }
}