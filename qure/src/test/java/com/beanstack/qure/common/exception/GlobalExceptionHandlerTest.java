package com.beanstack.qure.common.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;

import com.beanstack.qure.common.response.ApiResponse;
import com.beanstack.qure.doctor.exception.DoctorProfileNotFoundException;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void responseStatusExceptionPreservesStatusAndReason() {
        ResponseStatusException exception = new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "No queue found for the requested date"
        );

        ResponseEntity<ApiResponse<Void>> response =
                handler.handleResponseStatusException(exception);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertFalse(response.getBody().success());
        assertEquals(
                "No queue found for the requested date",
                response.getBody().message()
        );
    }

    @Test
    void doctorProfileNotFoundReturnsNotFoundWithMessage() {
        DoctorProfileNotFoundException exception =
                new DoctorProfileNotFoundException();

        ResponseEntity<ApiResponse<Void>> response =
                handler.handleDoctorProfileNotFound(exception);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertFalse(response.getBody().success());
        assertEquals("Doctor profile not found", response.getBody().message());
    }
}
