package com.beanstack.qure.patient.api;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.beanstack.qure.audit.api.dto.AppointmentAuditPageResponse;
import com.beanstack.qure.audit.application.AppointmentAuditQueryService;
import com.beanstack.qure.common.response.ApiResponse;
import com.beanstack.qure.patient.api.dto.PatientProfileRequest;
import com.beanstack.qure.patient.api.dto.PatientProfileResponse;
import com.beanstack.qure.patient.application.PatientProfileService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/patients")
@PreAuthorize("hasRole('PATIENT')")
public class PatientController {

    private final PatientProfileService patientProfileService;
	private final AppointmentAuditQueryService appointmentAuditQueryService;

    public PatientController(
            PatientProfileService patientProfileService,
			AppointmentAuditQueryService appointmentAuditQueryService
    ) {
        this.patientProfileService = patientProfileService;
		this.appointmentAuditQueryService = appointmentAuditQueryService;
    }

    @PutMapping("/me")
    public ResponseEntity<ApiResponse<PatientProfileResponse>>
    createOrUpdateProfile(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody PatientProfileRequest request
    ) {

        UUID userId = UUID.fromString(jwt.getSubject());

        PatientProfileResponse response =
                patientProfileService.createOrUpdateProfile(
                        userId,
                        request
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Patient profile saved successfully",
                        response
                )
        );
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<PatientProfileResponse>>
    getMyProfile(
            @AuthenticationPrincipal Jwt jwt
    ) {

        UUID userId = UUID.fromString(jwt.getSubject());

        PatientProfileResponse response =
                patientProfileService.getProfile(userId);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Patient profile retrieved successfully",
                        response
                )
        );
    }

    @GetMapping("/me/appointments/{appointmentId}/audit")
	public ResponseEntity<ApiResponse<AppointmentAuditPageResponse>>
	getAppointmentAuditHistory(
			@PathVariable UUID appointmentId,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size,
			@AuthenticationPrincipal Jwt jwt
	) {
		AppointmentAuditPageResponse response =
				appointmentAuditQueryService.getPatientAppointmentHistory(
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