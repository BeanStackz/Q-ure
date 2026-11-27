package com.beanstack.qure.patient.api;

import java.util.UUID;

import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;

import com.beanstack.qure.common.response.ApiResponse;

import com.beanstack.qure.patient.api.dto.PatientSummaryResponse;
import com.beanstack.qure.patient.application.PatientSummaryService;

@RestController
@RequestMapping("/api/v1/patients/me")
@PreAuthorize("hasRole('PATIENT')")
public class PatientSummaryController {

    private final PatientSummaryService patientSummaryService;

    public PatientSummaryController(
            PatientSummaryService patientSummaryService
    ) {
        this.patientSummaryService = patientSummaryService;
    }

    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<PatientSummaryResponse>> getSummary(
            @AuthenticationPrincipal Jwt jwt
    ) {

        UUID userId = UUID.fromString(jwt.getSubject());

        PatientSummaryResponse response =
                patientSummaryService.getSummary(userId);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Patient medical summary retrieved successfully",
                        response
                )
        );
    }
}