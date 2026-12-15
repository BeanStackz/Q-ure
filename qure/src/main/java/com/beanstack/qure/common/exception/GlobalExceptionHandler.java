package com.beanstack.qure.common.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import com.beanstack.qure.ai.application.AiSummaryFailureException;
import com.beanstack.qure.appointment.exception.AppointmentBookingConflictException;
import com.beanstack.qure.appointment.exception.AppointmentNotFoundException;
import com.beanstack.qure.appointment.exception.AppointmentSlotUnavailableException;
import com.beanstack.qure.appointment.exception.PatientBookingNotAllowedException;
import com.beanstack.qure.appointment.exception.PatientProfileRequiredException;
import com.beanstack.qure.common.response.ApiResponse;
import com.beanstack.qure.doctor.exception.InvalidAvailabilityDateException;
import com.beanstack.qure.notification.exception.NotificationNotFoundException;
import com.beanstack.qure.notification.exception.NotificationRetryNotAllowedException;
import com.beanstack.qure.doctor.exception.DoctorProfileNotFoundException;
import com.beanstack.qure.patient.exception.InvalidPatientAccountException;
import com.beanstack.qure.patient.exception.MedicalHistoryRecordNotFoundException;
import com.beanstack.qure.patient.exception.MedicalProfileNotFoundException;
import com.beanstack.qure.patient.exception.PatientAccountNotFoundException;
import com.beanstack.qure.patient.exception.PatientProfileNotFoundException;
import com.beanstack.qure.scheduling.exception.DoctorScheduleAccessDeniedException;
import com.beanstack.qure.scheduling.exception.DoctorScheduleConflictException;
import com.beanstack.qure.scheduling.exception.DoctorScheduleNotFoundException;
import com.beanstack.qure.scheduling.exception.InvalidDoctorScheduleException;
import com.beanstack.qure.scheduling.exception.InvalidScheduleExceptionRequestException;
import com.beanstack.qure.scheduling.exception.ScheduleExceptionConflictException;
import com.beanstack.qure.scheduling.exception.ScheduleExceptionNotFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger =
            LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<?> handleValidationException(
            MethodArgumentNotValidException exception
    ) {
        return ResponseEntity
                .badRequest()
                .body(ApiResponse.error("Request validation failed"));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleAccessDenied(
                    AccessDeniedException exception
    ) {
                return ResponseEntity
                        .status(HttpStatus.FORBIDDEN)
                        .body(ApiResponse.error("Access denied"));
    }

    @ExceptionHandler(AiSummaryFailureException.class)
    public ResponseEntity<ApiResponse<Void>> handleAiSummaryFailure(
            AiSummaryFailureException exception
    ) {
        return ResponseEntity
                .status(exception.status())
                .body(ApiResponse.error(
                        exception.errorCode(),
                        exception.safeMessage()
                ));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiResponse<Void>> handleResponseStatusException(
            ResponseStatusException exception
    ) {
        return ResponseEntity
                .status(exception.getStatusCode())
                .body(ApiResponse.error(
                        safeStatusMessage(exception.getStatusCode().value())
                ));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<?> handleGenericException(
            Exception exception
    ) {
        logger.error("Unhandled exception while processing request");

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
                        "Email address is already in use"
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

	@ExceptionHandler(PatientProfileNotFoundException.class)
	public ResponseEntity<ApiResponse<Void>> handlePatientProfileNotFound(
			PatientProfileNotFoundException ex
	) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND)
				.body(ApiResponse.error("Patient profile not found"));
	}

	@ExceptionHandler(PatientAccountNotFoundException.class)
	public ResponseEntity<ApiResponse<Void>> handlePatientAccountNotFound(
			PatientAccountNotFoundException ex
	) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND)
				.body(ApiResponse.error("Patient account not found"));
	}

	@ExceptionHandler(InvalidPatientAccountException.class)
	public ResponseEntity<ApiResponse<Void>> handleInvalidPatientAccount(
			InvalidPatientAccountException ex
	) {
		return ResponseEntity.status(HttpStatus.FORBIDDEN)
				.body(ApiResponse.error("Patient account is not eligible"));
	}

        @ExceptionHandler(MedicalProfileNotFoundException.class)
        public ResponseEntity<ApiResponse<Void>> handleMedicalProfileNotFound(
                MedicalProfileNotFoundException ex
        ) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.error("Medical profile not found"));
        }
        @ExceptionHandler(MedicalHistoryRecordNotFoundException.class)
        public ResponseEntity<ApiResponse<Void>> handleMedicalHistoryNotFound(
                MedicalHistoryRecordNotFoundException ex
        ) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.error("Medical history record not found"));
        }

        @ExceptionHandler(IllegalArgumentException.class)
        public ResponseEntity<ApiResponse<Void>> handleIllegalArgument(
                IllegalArgumentException ex
        ) {
        return ResponseEntity.badRequest()
                .body(ApiResponse.error("Invalid request"));
        }
        @ExceptionHandler(DoctorScheduleNotFoundException.class)
		public ResponseEntity<ApiResponse<Void>> handleDoctorScheduleNotFound(
				DoctorScheduleNotFoundException exception
		) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND)
					.body(ApiResponse.error("Doctor schedule not found"));
		}

		@ExceptionHandler(DoctorScheduleAccessDeniedException.class)
		public ResponseEntity<ApiResponse<Void>> handleDoctorScheduleAccessDenied(
				DoctorScheduleAccessDeniedException exception
		) {
			return ResponseEntity.status(HttpStatus.FORBIDDEN)
					.body(ApiResponse.error("Access denied to doctor schedule"));
		}

		@ExceptionHandler(DoctorScheduleConflictException.class)
		public ResponseEntity<ApiResponse<Void>> handleDoctorScheduleConflict(
				DoctorScheduleConflictException exception
		) {
			return ResponseEntity.status(HttpStatus.CONFLICT)
					.body(ApiResponse.error(
                            "Doctor schedule conflicts with an existing schedule"
                    ));
		}

		@ExceptionHandler(InvalidDoctorScheduleException.class)
		public ResponseEntity<ApiResponse<Void>> handleInvalidDoctorSchedule(
				InvalidDoctorScheduleException exception
		) {
			return ResponseEntity.status(HttpStatus.BAD_REQUEST)
					.body(ApiResponse.error("Invalid doctor schedule request"));
		}
        @ExceptionHandler(ScheduleExceptionNotFoundException.class)
        public ResponseEntity<ApiResponse<Void>> handleScheduleExceptionNotFound(
                ScheduleExceptionNotFoundException exception
        ) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.error("Schedule exception not found"));
        }

        @ExceptionHandler(ScheduleExceptionConflictException.class)
        public ResponseEntity<ApiResponse<Void>> handleScheduleExceptionConflict(
                ScheduleExceptionConflictException exception
        ) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ApiResponse.error(
                        "Schedule exception conflicts with an existing schedule"
                ));
        }

        @ExceptionHandler(InvalidScheduleExceptionRequestException.class)
        public ResponseEntity<ApiResponse<Void>> handleInvalidScheduleException(
                InvalidScheduleExceptionRequestException exception
        ) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error("Invalid schedule exception request"));
        }

        @ExceptionHandler(InvalidAvailabilityDateException.class)
        public ResponseEntity<ApiResponse<Void>> handleInvalidAvailabilityDate(
                InvalidAvailabilityDateException exception
        ) {
        return ResponseEntity.badRequest().body(
                ApiResponse.error("Invalid availability date")
        );
        }

        @ExceptionHandler(DoctorProfileNotFoundException.class)
        public ResponseEntity<ApiResponse<Void>> handleDoctorProfileNotFound(
                DoctorProfileNotFoundException exception
        ) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                ApiResponse.error("Doctor profile not found")
        );
        }

        @ExceptionHandler(AppointmentSlotUnavailableException.class)
        public ResponseEntity<ApiResponse<Void>> handleAppointmentSlotUnavailable(
                AppointmentSlotUnavailableException exception
        ) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(
                ApiResponse.error("Appointment slot is unavailable")
        );
        }

        @ExceptionHandler(AppointmentBookingConflictException.class)
        public ResponseEntity<ApiResponse<Void>> handleAppointmentBookingConflict(
                AppointmentBookingConflictException exception
        ) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(
                ApiResponse.error("Appointment booking conflicts with existing data")
        );
        }

        @ExceptionHandler(PatientBookingNotAllowedException.class)
        public ResponseEntity<ApiResponse<Void>> handlePatientBookingNotAllowed(
                PatientBookingNotAllowedException exception
        ) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(
                ApiResponse.error("Patient is not allowed to book this appointment")
        );
        }

        @ExceptionHandler(PatientProfileRequiredException.class)
        public ResponseEntity<ApiResponse<Void>> handlePatientProfileRequired(
                PatientProfileRequiredException exception
        ) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
                ApiResponse.error("A patient profile is required")
        );
        }

        @ExceptionHandler(DataIntegrityViolationException.class)
        public ResponseEntity<ApiResponse<Void>> handleAppointmentDataConflict(
                DataIntegrityViolationException exception
        ) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(
                ApiResponse.error(
                        "The appointment conflicts with an existing booking"
                )
        );
        }
        @ExceptionHandler(AppointmentNotFoundException.class)
        public ResponseEntity<ApiResponse<Void>> handleAppointmentNotFound(
                AppointmentNotFoundException exception
        ) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                ApiResponse.error("Appointment not found")
        );
        }

        @ExceptionHandler(AppointmentCancellationNotAllowedException.class)
        public ResponseEntity<ApiResponse<Void>> handleCancellationNotAllowed(
                AppointmentCancellationNotAllowedException ex
        ) {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(ApiResponse.error("Appointment cancellation is not allowed"));
        }

        @ExceptionHandler(AppointmentReschedulingNotAllowedException.class)
        public ResponseEntity<ApiResponse<Void>> handleReschedulingNotAllowed(
                AppointmentReschedulingNotAllowedException ex
        ) {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(ApiResponse.error("Appointment rescheduling is not allowed"));
        }

        @ExceptionHandler(AppointmentStatusTransitionException.class)
        public ResponseEntity<ApiResponse<Void>> handleAppointmentStatusTransition(
                AppointmentStatusTransitionException ex
        ) {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(ApiResponse.error(
                        "Appointment status transition is not allowed"
                ));
        }

        @ExceptionHandler(NotificationNotFoundException.class)
        public ResponseEntity<ApiResponse<Void>> handleNotificationNotFound(
                NotificationNotFoundException exception
        ) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.error("Notification not found"));
        }
       
        @ExceptionHandler(NotificationRetryNotAllowedException.class)
        public ResponseEntity<ApiResponse<Void>> handleNotificationRetryNotAllowed(
                NotificationRetryNotAllowedException exception
        ) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                    .body(ApiResponse.error("Notification retry is not allowed"));
        }

        private String safeStatusMessage(int statusCode) {
            return switch (statusCode) {
                case 400 -> "Invalid request";
                case 401 -> "Authentication is required";
                case 403 -> "Access denied";
                case 404 -> "Resource not found";
                case 409 -> "Request conflicts with the current state";
                case 413 -> "Request exceeds the allowed size";
                case 415 -> "Unsupported request format";
                case 422 -> "Request could not be processed";
                case 429 -> "Too many requests";
                case 502 -> "Unable to complete the request";
                case 503 -> "Service is temporarily unavailable";
                case 504 -> "Request timed out";
                default -> "An unexpected error occurred";
            };
        }
}