package com.beanstack.qure.consultation.api;


import com.beanstack.qure.common.response.ApiResponse;
import com.beanstack.qure.consultation.api.dto.ConsultationVitalsRequest;
import com.beanstack.qure.consultation.api.dto.ConsultationVitalsResponse;
import com.beanstack.qure.consultation.application.ConsultationVitalsService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/doctors/me/consultations")
@PreAuthorize("hasRole('DOCTOR')")
public class DoctorConsultationVitalsController {

    private final ConsultationVitalsService vitalsService;

    public DoctorConsultationVitalsController(
            ConsultationVitalsService vitalsService
    ) {
        this.vitalsService = vitalsService;
    }

    @PutMapping("/{consultationId}/vitals")
    public ResponseEntity<ApiResponse<ConsultationVitalsResponse>> saveVitals(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID consultationId,
            @Valid @RequestBody ConsultationVitalsRequest request
    ) {
        UUID doctorUserId = UUID.fromString(jwt.getSubject());

        ConsultationVitalsResponse response = vitalsService.saveVitals(
                doctorUserId,
                consultationId,
                request
        );

        return ResponseEntity.ok(
                ApiResponse.success("Consultation vitals saved successfully", response)
        );
    }

    @GetMapping("/{consultationId}/vitals")
    public ResponseEntity<ApiResponse<ConsultationVitalsResponse>> getVitals(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID consultationId
    ) {
        UUID doctorUserId = UUID.fromString(jwt.getSubject());

        ConsultationVitalsResponse response = vitalsService.getVitals(
                doctorUserId,
                consultationId
        );

        return ResponseEntity.ok(
                ApiResponse.success("Consultation vitals retrieved successfully", response)
        );
    }
}