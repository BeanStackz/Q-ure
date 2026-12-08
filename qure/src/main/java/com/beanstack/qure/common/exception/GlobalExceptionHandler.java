package com.beanstack.qure.common.exception;

import java.util.HashMap;
import java.util.Map;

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

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleAccessDenied(
                    AccessDeniedException exception
    ) {
                return ResponseEntity
                        .status(HttpStatus.FORBIDDEN)
                        .body(ApiResponse.error("Access denied"));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiResponse<Void>> handleResponseStatusException(
            ResponseStatusException exception
    ) {
        return ResponseEntity
                .status(exception.getStatusCode())
                .body(ApiResponse.error(exception.getReason()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<?> handleGenericException(
            Exception exception
    ) {
        logger.error("Unhandled exception while processing request", exception);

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

	@ExceptionHandler(PatientProfileNotFoundException.class)
	public ResponseEntity<ApiResponse<Void>> handlePatientProfileNotFound(
			PatientProfileNotFoundException ex
	) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND)
				.body(ApiResponse.error(ex.getMessage()));
	}

	@ExceptionHandler(PatientAccountNotFoundException.class)
	public ResponseEntity<ApiResponse<Void>> handlePatientAccountNotFound(
			PatientAccountNotFoundException ex
	) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND)
				.body(ApiResponse.error(ex.getMessage()));
	}

	@ExceptionHandler(InvalidPatientAccountException.class)
	public ResponseEntity<ApiResponse<Void>> handleInvalidPatientAccount(
			InvalidPatientAccountException ex
	) {
		return ResponseEntity.status(HttpStatus.FORBIDDEN)
				.body(ApiResponse.error(ex.getMessage()));
	}

        @ExceptionHandler(MedicalProfileNotFoundException.class)
        public ResponseEntity<ApiResponse<Void>> handleMedicalProfileNotFound(
                MedicalProfileNotFoundException ex
        ) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.error(ex.getMessage()));
        }
        @ExceptionHandler(MedicalHistoryRecordNotFoundException.class)
        public ResponseEntity<ApiResponse<Void>> handleMedicalHistoryNotFound(
                MedicalHistoryRecordNotFoundException ex
        ) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.error(ex.getMessage()));
        }

        @ExceptionHandler(IllegalArgumentException.class)
        public ResponseEntity<ApiResponse<Void>> handleIllegalArgument(
                IllegalArgumentException ex
        ) {
        return ResponseEntity.badRequest()
                .body(ApiResponse.error(ex.getMessage()));
        }
        @ExceptionHandler(DoctorScheduleNotFoundException.class)
		public ResponseEntity<ApiResponse<Void>> handleDoctorScheduleNotFound(
				DoctorScheduleNotFoundException exception
		) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND)
					.body(ApiResponse.error(exception.getMessage()));
		}

		@ExceptionHandler(DoctorScheduleAccessDeniedException.class)
		public ResponseEntity<ApiResponse<Void>> handleDoctorScheduleAccessDenied(
				DoctorScheduleAccessDeniedException exception
		) {
			return ResponseEntity.status(HttpStatus.FORBIDDEN)
					.body(ApiResponse.error(exception.getMessage()));
		}

		@ExceptionHandler(DoctorScheduleConflictException.class)
		public ResponseEntity<ApiResponse<Void>> handleDoctorScheduleConflict(
				DoctorScheduleConflictException exception
		) {
			return ResponseEntity.status(HttpStatus.CONFLICT)
					.body(ApiResponse.error(exception.getMessage()));
		}

		@ExceptionHandler(InvalidDoctorScheduleException.class)
		public ResponseEntity<ApiResponse<Void>> handleInvalidDoctorSchedule(
				InvalidDoctorScheduleException exception
		) {
			return ResponseEntity.status(HttpStatus.BAD_REQUEST)
					.body(ApiResponse.error(exception.getMessage()));
		}
        @ExceptionHandler(ScheduleExceptionNotFoundException.class)
        public ResponseEntity<ApiResponse<Void>> handleScheduleExceptionNotFound(
                ScheduleExceptionNotFoundException exception
        ) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.error(exception.getMessage()));
        }

        @ExceptionHandler(ScheduleExceptionConflictException.class)
        public ResponseEntity<ApiResponse<Void>> handleScheduleExceptionConflict(
                ScheduleExceptionConflictException exception
        ) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ApiResponse.error(exception.getMessage()));
        }

        @ExceptionHandler(InvalidScheduleExceptionRequestException.class)
        public ResponseEntity<ApiResponse<Void>> handleInvalidScheduleException(
                InvalidScheduleExceptionRequestException exception
        ) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error(exception.getMessage()));
        }

        @ExceptionHandler(InvalidAvailabilityDateException.class)
        public ResponseEntity<ApiResponse<Void>> handleInvalidAvailabilityDate(
                InvalidAvailabilityDateException exception
        ) {
        return ResponseEntity.badRequest().body(
                ApiResponse.error(exception.getMessage())
        );
        }

        @ExceptionHandler(DoctorProfileNotFoundException.class)
        public ResponseEntity<ApiResponse<Void>> handleDoctorProfileNotFound(
                DoctorProfileNotFoundException exception
        ) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                ApiResponse.error(exception.getMessage())
        );
        }

        @ExceptionHandler(AppointmentSlotUnavailableException.class)
        public ResponseEntity<ApiResponse<Void>> handleAppointmentSlotUnavailable(
                AppointmentSlotUnavailableException exception
        ) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(
                ApiResponse.error(exception.getMessage())
        );
        }

        @ExceptionHandler(AppointmentBookingConflictException.class)
        public ResponseEntity<ApiResponse<Void>> handleAppointmentBookingConflict(
                AppointmentBookingConflictException exception
        ) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(
                ApiResponse.error(exception.getMessage())
        );
        }

        @ExceptionHandler(PatientBookingNotAllowedException.class)
        public ResponseEntity<ApiResponse<Void>> handlePatientBookingNotAllowed(
                PatientBookingNotAllowedException exception
        ) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(
                ApiResponse.error(exception.getMessage())
        );
        }

        @ExceptionHandler(PatientProfileRequiredException.class)
        public ResponseEntity<ApiResponse<Void>> handlePatientProfileRequired(
                PatientProfileRequiredException exception
        ) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
                ApiResponse.error(exception.getMessage())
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
                ApiResponse.error(exception.getMessage())
        );
        }

        @ExceptionHandler(AppointmentCancellationNotAllowedException.class)
        public ResponseEntity<ApiResponse<Void>> handleCancellationNotAllowed(
                AppointmentCancellationNotAllowedException ex
        ) {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(ApiResponse.error(ex.getMessage()));
        }

        @ExceptionHandler(AppointmentReschedulingNotAllowedException.class)
        public ResponseEntity<ApiResponse<Void>> handleReschedulingNotAllowed(
                AppointmentReschedulingNotAllowedException ex
        ) {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(ApiResponse.error(ex.getMessage()));
        }

        @ExceptionHandler(AppointmentStatusTransitionException.class)
        public ResponseEntity<ApiResponse<Void>> handleAppointmentStatusTransition(
                AppointmentStatusTransitionException ex
        ) {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(ApiResponse.error(ex.getMessage()));
        }

        @ExceptionHandler(NotificationNotFoundException.class)
        public ResponseEntity<ApiResponse<Void>> handleNotificationNotFound(
                NotificationNotFoundException exception
        ) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.error(exception.getMessage()));
        }
       
        @ExceptionHandler(NotificationRetryNotAllowedException.class)
        public ResponseEntity<ApiResponse<Void>> handleNotificationRetryNotAllowed(
                NotificationRetryNotAllowedException exception
        ) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error(exception.getMessage()));
        }
}