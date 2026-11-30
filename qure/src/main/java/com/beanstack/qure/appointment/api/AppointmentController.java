package com.beanstack.qure.appointment.api;

import com.beanstack.qure.appointment.api.dto.AppointmentBookingRequest;
import com.beanstack.qure.appointment.api.dto.AppointmentCancellationRequest;
import com.beanstack.qure.appointment.api.dto.AppointmentCancellationResponse;
import com.beanstack.qure.appointment.api.dto.AppointmentPageResponse;
import com.beanstack.qure.appointment.api.dto.AppointmentRescheduleRequest;
import com.beanstack.qure.appointment.api.dto.AppointmentResponse;
import com.beanstack.qure.appointment.application.AppointmentBookingService;
import com.beanstack.qure.appointment.application.AppointmentManagementService;
import com.beanstack.qure.appointment.application.PatientAppointmentService;
import com.beanstack.qure.appointment.domain.AppointmentStatus;
import com.beanstack.qure.common.response.ApiResponse;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/patients/me/appointments")
public class AppointmentController {

    private final AppointmentBookingService appointmentBookingService;
	private final PatientAppointmentService patientAppointmentService;
	private final AppointmentManagementService appointmentManagementService;

    public AppointmentController(
            AppointmentBookingService appointmentBookingService,
			PatientAppointmentService patientAppointmentService,
			AppointmentManagementService appointmentManagementService
    ) {
        this.appointmentBookingService = appointmentBookingService;
		this.patientAppointmentService = patientAppointmentService;
		this.appointmentManagementService = appointmentManagementService;
    }

    @PostMapping
    @PreAuthorize("hasRole('PATIENT')")
    public ApiResponse<AppointmentResponse> bookAppointment(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody AppointmentBookingRequest request
    ) {
        UUID patientUserId = UUID.fromString(jwt.getSubject());

        AppointmentResponse response =
                appointmentBookingService.bookAppointment(
                        patientUserId,
                        request
                );

        return ApiResponse.success(
                "Appointment booked successfully",
                response
        );
    }

    @GetMapping
	@PreAuthorize("hasRole('PATIENT')")
	public ApiResponse<AppointmentPageResponse> getAppointments(
			@AuthenticationPrincipal Jwt jwt,

			@RequestParam(defaultValue = "0") int page,

			@RequestParam(defaultValue = "10") int size,

			@RequestParam(required = false) AppointmentStatus status
	) {
		return ApiResponse.success(
				"Appointments retrieved successfully",
				patientAppointmentService.getAppointments(
						UUID.fromString(jwt.getSubject()),
						status,
						page,
						size
				)
		);
	}

	@GetMapping("/upcoming")
	@PreAuthorize("hasRole('PATIENT')")
	public ApiResponse<AppointmentPageResponse> getUpcomingAppointments(
			@AuthenticationPrincipal Jwt jwt,

			@RequestParam(defaultValue = "0") int page,

			@RequestParam(defaultValue = "10") int size
	) {
		return ApiResponse.success(
				"Upcoming appointments retrieved successfully",
				patientAppointmentService.getUpcomingAppointments(
						UUID.fromString(jwt.getSubject()),
						page,
						size
				)
		);
	}

	@GetMapping("/history")
	@PreAuthorize("hasRole('PATIENT')")
	public ApiResponse<AppointmentPageResponse> getAppointmentHistory(
			@AuthenticationPrincipal Jwt jwt,

			@RequestParam(defaultValue = "0") int page,

			@RequestParam(defaultValue = "10") int size,

			@RequestParam(required = false) AppointmentStatus status
	) {
		return ApiResponse.success(
				"Appointment history retrieved successfully",
				patientAppointmentService.getAppointmentHistory(
						UUID.fromString(jwt.getSubject()),
						status,
						page,
						size
				)
		);
	}

	@GetMapping("/{appointmentId}")
	@PreAuthorize("hasRole('PATIENT')")
	public ApiResponse<AppointmentResponse> getAppointmentDetails(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable UUID appointmentId
	) {
		return ApiResponse.success(
				"Appointment details retrieved successfully",
				patientAppointmentService.getAppointmentDetails(
						UUID.fromString(jwt.getSubject()),
						appointmentId
				)
		);
	}

	@PostMapping("/{appointmentId}/cancel")
	@PreAuthorize("hasRole('PATIENT')")
	public ResponseEntity<AppointmentCancellationResponse> cancelAppointment(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable UUID appointmentId,
			@Valid @RequestBody AppointmentCancellationRequest request
	) {
		UUID patientUserId = UUID.fromString(jwt.getSubject());

		AppointmentCancellationResponse response =
				appointmentManagementService.cancelAppointment(
						patientUserId,
						appointmentId,
						request.reason()
				);

		return ResponseEntity.ok(response);
	}

	@PostMapping("/{appointmentId}/reschedule")
	@PreAuthorize("hasRole('PATIENT')")
	public ResponseEntity<AppointmentResponse> rescheduleAppointment(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable UUID appointmentId,
			@Valid @RequestBody AppointmentRescheduleRequest request
	) {
		UUID patientUserId = UUID.fromString(jwt.getSubject());

		AppointmentResponse response =
				appointmentManagementService.rescheduleAppointment(
						patientUserId,
						appointmentId,
						request
				);

		return ResponseEntity.ok(response);
	}
}