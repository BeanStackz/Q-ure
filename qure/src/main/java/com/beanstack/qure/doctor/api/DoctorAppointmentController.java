
package com.beanstack.qure.doctor.api;

import com.beanstack.qure.audit.api.dto.AppointmentAuditPageResponse;
import com.beanstack.qure.audit.application.AppointmentAuditQueryService;
import com.beanstack.qure.common.response.ApiResponse;
import com.beanstack.qure.doctor.api.dto.DoctorAppointmentPageResponse;
import com.beanstack.qure.doctor.api.dto.DoctorAppointmentResponse;
import com.beanstack.qure.doctor.api.dto.DoctorDailyAppointmentResponse;

import com.beanstack.qure.doctor.application.DoctorAppointmentService;
import com.beanstack.qure.doctor.application.DoctorAppointmentLifecycleService;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/doctors/me/appointments")
@PreAuthorize("hasRole('DOCTOR')")
@Validated
public class DoctorAppointmentController {

    private final DoctorAppointmentService doctorAppointmentService;
    private final DoctorAppointmentLifecycleService lifecycleService;
	private final AppointmentAuditQueryService appointmentAuditQueryService;

    public DoctorAppointmentController(
            DoctorAppointmentService doctorAppointmentService,
            DoctorAppointmentLifecycleService lifecycleService,
			AppointmentAuditQueryService appointmentAuditQueryService
    ) {
        this.doctorAppointmentService = doctorAppointmentService;
        this.lifecycleService = lifecycleService;
		this.appointmentAuditQueryService = appointmentAuditQueryService;
    }

    // Get today's appointments
    @GetMapping("/today")
    public ResponseEntity<DoctorDailyAppointmentResponse> getTodayAppointments(
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID doctorUserId = UUID.fromString(jwt.getSubject());

        return ResponseEntity.ok(
                doctorAppointmentService.getTodayAppointments(doctorUserId)
        );
    }

    // Get appointments for a particular date
    @GetMapping
    public ResponseEntity<DoctorDailyAppointmentResponse> getAppointmentsByDate(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date
    ) {
        UUID doctorUserId = UUID.fromString(jwt.getSubject());

        return ResponseEntity.ok(
                doctorAppointmentService.getAppointmentsByDate(
                        doctorUserId,
                        date
                )
        );
    }

    // Get upcoming appointments
    @GetMapping("/upcoming")
    public ResponseEntity<DoctorAppointmentPageResponse> getUpcomingAppointments(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0")
            @Min(0) int page,
            @RequestParam(defaultValue = "10")
            @Min(1) @Max(50) int size
    ) {
        UUID doctorUserId = UUID.fromString(jwt.getSubject());

        return ResponseEntity.ok(
                doctorAppointmentService.getUpcomingAppointments(
                        doctorUserId,
                        page,
                        size
                )
        );
    }

    // Get all appointments
    @GetMapping("/all")
    public ResponseEntity<DoctorAppointmentPageResponse> getAllAppointments(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0")
            @Min(0) int page,
            @RequestParam(defaultValue = "10")
            @Min(1) @Max(50) int size
    ) {
        UUID doctorUserId = UUID.fromString(jwt.getSubject());

        return ResponseEntity.ok(
                doctorAppointmentService.getAllAppointments(
                        doctorUserId,
                        page,
                        size
                )
        );
    }

    // Get individual appointment details
    @GetMapping("/{appointmentId}")
    public ResponseEntity<DoctorAppointmentResponse> getAppointmentDetails(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID appointmentId
    ) {
        UUID doctorUserId = UUID.fromString(jwt.getSubject());

        return ResponseEntity.ok(
                doctorAppointmentService.getAppointmentDetails(
                        doctorUserId,
                        appointmentId
                )
        );
    }

    @GetMapping("/{appointmentId}/consultation")
    public ResponseEntity<ApiResponse<UUID>> getAppointmentConsultation(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID appointmentId
    ) {
        UUID doctorUserId = UUID.fromString(jwt.getSubject());
        UUID consultationId =
                doctorAppointmentService.getAppointmentConsultationId(
                        doctorUserId,
                        appointmentId
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Consultation retrieved successfully",
                        consultationId
                )
        );
    }

    // Check in patient
    @PatchMapping("/{appointmentId}/check-in")
    public ResponseEntity<Void> checkIn(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID appointmentId
    ) {
        lifecycleService.checkIn(
                UUID.fromString(jwt.getSubject()),
                appointmentId
        );

        return ResponseEntity.noContent().build();
    }

    // Start consultation
    @PatchMapping("/{appointmentId}/start")
    public ResponseEntity<Void> startConsultation(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID appointmentId
    ) {
        lifecycleService.startConsultation(
                UUID.fromString(jwt.getSubject()),
                appointmentId
        );

        return ResponseEntity.noContent().build();
    }

    // Complete consultation
    @PatchMapping("/{appointmentId}/complete")
    public ResponseEntity<Void> completeConsultation(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID appointmentId
    ) {
        lifecycleService.completeConsultation(
                UUID.fromString(jwt.getSubject()),
                appointmentId
        );

        return ResponseEntity.noContent().build();
    }

    // Mark patient as no-show
    @PatchMapping("/{appointmentId}/no-show")
    public ResponseEntity<Void> markNoShow(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID appointmentId
    ) {
        lifecycleService.markNoShow(
                UUID.fromString(jwt.getSubject()),
                appointmentId
        );

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{appointmentId}/audit")
	public ResponseEntity<ApiResponse<AppointmentAuditPageResponse>>
	getAppointmentAuditHistory(
			@PathVariable UUID appointmentId,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size,
			@AuthenticationPrincipal Jwt jwt
	) {
		AppointmentAuditPageResponse response =
				appointmentAuditQueryService.getDoctorAppointmentHistory(
						UUID.fromString(jwt.getSubject()),
						appointmentId,
						page,
						size
				);

		return ResponseEntity.ok(
				ApiResponse.success( "Appointment audit history retrieved successfully",response)
		);
	}
}
