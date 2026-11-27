package com.beanstack.qure.common.exception;

import java.util.HashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.beanstack.qure.common.response.ApiResponse;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<?> handleValidationException(
            MethodArgumentNotValidException exception
    ) {

        Map<String, String> errors = new HashMap<>();

        exception.getBindingResult()
                .getFieldErrors()
                .forEach(error ->
                        errors.put(
                                error.getField(),
                                error.getDefaultMessage()
                        )
                );

        return ResponseEntity
                .badRequest()
                .body(
                        ApiResponse.error(
                                "Request validation failed: " + errors
                        )
                );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<?> handleGenericException(
            Exception exception
    ) {

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(
                        ApiResponse.error(
                                "An unexpected error occurred"
                        )
                );
    }

    @ExceptionHandler({
        InvalidRefreshTokenException.class,
        RefreshTokenReuseException.class
    })
    public ResponseEntity<?> handleRefreshTokenException(
            RuntimeException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(ApiResponse.error(
                        "Invalid or expired refresh token"
                ));
    }

    @ExceptionHandler(
        org.springframework.security.core.AuthenticationException.class
    )
    public ResponseEntity<?> handleAuthenticationException(
            org.springframework.security.core.AuthenticationException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(ApiResponse.error(
                        "Invalid email or password"
                ));
    }

    @ExceptionHandler (EmailAlreadyExistsException.class)
    public ResponseEntity<?> handleEmailAlreadyExistsException(
            EmailAlreadyExistsException exception
    ) {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(ApiResponse.error(
                        exception.getMessage()
                ));
    }

    @ExceptionHandler(
			org.springframework.security.authentication.BadCredentialsException.class
	)
	public ResponseEntity<?> handleBadCredentials(
			org.springframework.security.authentication.BadCredentialsException exception
	) {
		return ResponseEntity
				.status(HttpStatus.UNAUTHORIZED)
				.body(
						ApiResponse.error("Invalid credentials")
				);
	}
}