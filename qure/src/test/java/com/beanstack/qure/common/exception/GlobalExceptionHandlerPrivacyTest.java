package com.beanstack.qure.common.exception;

import com.beanstack.qure.ai.application.AiSummaryFailureException;
import com.beanstack.qure.common.response.ApiResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GlobalExceptionHandlerPrivacyTest {

    private static final String SENSITIVE_DETAIL =
            "patient note and provider response must remain private";

    private final GlobalExceptionHandler handler =
            new GlobalExceptionHandler();

    @Test
    void aiFailureResponseContainsOnlySafeCodeAndMessage() {
        var response = handler.handleAiSummaryFailure(
                new AiSummaryFailureException("MODEL_PROVIDER_UNAVAILABLE")
        );

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(
                "MODEL_PROVIDER_UNAVAILABLE",
                response.getBody().code()
        );
        assertEquals(
                "AI summarization is temporarily unavailable. Please try again later.",
                response.getBody().message()
        );
        assertFalse(response.getBody().message().contains(SENSITIVE_DETAIL));
    }

    @Test
    void summaryPersistenceFailureHasSafeCodeAndMessage() {
        var response = handler.handleAiSummaryFailure(
                new AiSummaryFailureException("SUMMARY_PERSISTENCE_FAILED")
        );

        assertEquals(HttpStatus.BAD_GATEWAY, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(
                "SUMMARY_PERSISTENCE_FAILED",
                response.getBody().code()
        );
        assertEquals(
                "AI returned a summary, but it could not be saved. Please try again later.",
                response.getBody().message()
        );
        assertFalse(response.getBody().message().contains(SENSITIVE_DETAIL));
    }

    @Test
    void tokenBudgetFailureReturnsSafePayloadTooLargeResponse() {
        var response = handler.handleAiSummaryFailure(
                new AiSummaryFailureException("INPUT_TOKEN_BUDGET_EXCEEDED")
        );

        assertEquals(HttpStatus.CONTENT_TOO_LARGE, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(
                "INPUT_TOKEN_BUDGET_EXCEEDED",
                response.getBody().code()
        );
        assertEquals(
                "Input exceeds the allowed size for AI summarization.",
                response.getBody().message()
        );
        assertFalse(response.getBody().message().contains(SENSITIVE_DETAIL));
    }

    @Test
    void responseStatusReasonIsNotReturned() {
        ResponseStatusException exception = new ResponseStatusException(
                HttpStatus.BAD_GATEWAY,
                SENSITIVE_DETAIL
        );

        var response = handler.handleResponseStatusException(exception);

        assertEquals(HttpStatus.BAD_GATEWAY, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(
                "Unable to complete the request",
                response.getBody().message()
        );
        assertFalse(response.getBody().message().contains(SENSITIVE_DETAIL));
    }

    @Test
    void genericExceptionMessageIsNotReturned() {
        var response = handler.handleGenericException(
                new IllegalStateException(SENSITIVE_DETAIL)
        );

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        ApiResponse<?> body = (ApiResponse<?>) response.getBody();
        assertNotNull(body);
        assertEquals("An unexpected error occurred", body.message());
        assertFalse(body.message().contains(SENSITIVE_DETAIL));
    }

    @Test
    void errorCodeIsSerializedOnlyWhenPresent() throws Exception {
        ObjectMapper objectMapper = new ObjectMapper();

        String genericError = objectMapper.writeValueAsString(
                ApiResponse.error("A safe error")
        );
        String codedError = objectMapper.writeValueAsString(
                ApiResponse.error(
                        "MODEL_CALL_FAILED",
                        "Unable to generate the AI summary."
                )
        );

        assertFalse(genericError.contains("\"code\""));
        assertTrue(codedError.contains("\"code\":\"MODEL_CALL_FAILED\""));
    }
}
