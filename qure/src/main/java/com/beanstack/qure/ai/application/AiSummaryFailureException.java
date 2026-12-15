package com.beanstack.qure.ai.application;

import org.springframework.http.HttpStatus;

public final class AiSummaryFailureException extends RuntimeException {

    private final String errorCode;
    private final HttpStatus status;
    private final String safeMessage;

    public AiSummaryFailureException(String errorCode) {
        super(null, null, false, false);

        Failure failure = failureFor(errorCode);
        this.errorCode = failure.errorCode();
        this.status = failure.status();
        this.safeMessage = failure.safeMessage();
    }

    public String errorCode() {
        return errorCode;
    }

    public HttpStatus status() {
        return status;
    }

    public String safeMessage() {
        return safeMessage;
    }

    private static Failure failureFor(String errorCode) {
        return switch (errorCode) {
            case "INPUT_TOKEN_BUDGET_EXCEEDED" -> new Failure(
                    errorCode,
                    HttpStatus.CONTENT_TOO_LARGE,
                    "Input exceeds the allowed size for AI summarization."
            );
            case "OUTPUT_VALIDATION_FAILED" -> new Failure(
                    errorCode,
                    HttpStatus.BAD_GATEWAY,
                    "AI returned an invalid summary. Please try again later."
            );
            case "SUMMARY_PERSISTENCE_FAILED" -> new Failure(
                    errorCode,
                    HttpStatus.BAD_GATEWAY,
                    "AI returned a summary, but it could not be saved. Please try again later."
            );
            case "MODEL_RATE_LIMIT_OR_QUOTA" -> new Failure(
                    errorCode,
                    HttpStatus.TOO_MANY_REQUESTS,
                    "AI summarization is temporarily rate-limited. Please try again later."
            );
            case "MODEL_PROVIDER_UNAVAILABLE" -> new Failure(
                    errorCode,
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "AI summarization is temporarily unavailable. Please try again later."
            );
            case "MODEL_NETWORK_OR_TIMEOUT" -> new Failure(
                    errorCode,
                    HttpStatus.GATEWAY_TIMEOUT,
                    "AI summarization did not respond in time. Please try again later."
            );
            case "MODEL_AUTHENTICATION_FAILED",
                    "MODEL_PERMISSION_DENIED" -> new Failure(
                    errorCode,
                    HttpStatus.BAD_GATEWAY,
                    "AI summarization is temporarily unavailable. Please try again later."
            );
            case "MODEL_INVALID_REQUEST",
                    "MODEL_INVALID_RESPONSE",
                    "MODEL_CALL_FAILED" -> new Failure(
                    errorCode,
                    HttpStatus.BAD_GATEWAY,
                    "Unable to generate the AI summary. Please try again later."
            );
            default -> new Failure(
                    "MODEL_CALL_FAILED",
                    HttpStatus.BAD_GATEWAY,
                    "Unable to generate the AI summary. Please try again later."
            );
        };
    }

    private record Failure(
            String errorCode,
            HttpStatus status,
            String safeMessage
    ) {}
}
