package com.beanstack.qure.ai.application;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class AiSafeLogger {

    public void generationStarted(String summaryType) {
        log.info(
                "AI summary generation started. summaryType={}",
                safeSummaryType(summaryType)
        );
    }

    public void generationCompleted(
            String summaryType,
            long durationMs
    ) {
        log.info(
                "AI summary generation completed. summaryType={}, durationMs={}",
                safeSummaryType(summaryType),
                Math.max(0, durationMs)
        );
    }

    public void generationFailed(
            String summaryType,
            String errorCode
    ) {
        log.warn(
                "AI summary generation failed. summaryType={}, errorCode={}",
                safeSummaryType(summaryType),
                safeErrorCode(errorCode)
        );
    }

    private String safeSummaryType(String value) {
        if ("CONSULTATION".equals(value)
                || "PATIENT_HISTORY".equals(value)) {
            return value;
        }

        return "UNKNOWN";
    }

    private String safeErrorCode(String value) {
        if (value == null || !value.matches("[A-Z0-9_]{1,64}")) {
            return "UNKNOWN_ERROR";
        }

        return value;
    }
}
