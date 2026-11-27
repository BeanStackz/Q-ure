package com.beanstack.qure.patient.api;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.beanstack.qure.common.response.ApiResponse;

import com.beanstack.qure.patient.api.dto.MedicalProfileRequest;
import com.beanstack.qure.patient.api.dto.MedicalProfileResponse;

import com.beanstack.qure.patient.application.MedicalProfileService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/patients/me/medical-profile")
@PreAuthorize("hasRole('PATIENT')")
public class MedicalProfileController {

    private final MedicalProfileService medicalProfileService;

    public MedicalProfileController(
            MedicalProfileService medicalProfileService
    ) {
        this.medicalProfileService = medicalProfileService;
    }

    @PutMapping
    public ResponseEntity<ApiResponse<MedicalProfileResponse>> update(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody MedicalProfileRequest request
    ) {

        UUID userId = UUID.fromString(jwt.getSubject());

        MedicalProfileResponse response =
                medicalProfileService.createOrUpdate(userId, request);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Medical profile saved successfully",
                        response
                )
        );
    }

    @GetMapping
    public ResponseEntity<ApiResponse<MedicalProfileResponse>> get(
            @AuthenticationPrincipal Jwt jwt
    ) {

        UUID userId = UUID.fromString(jwt.getSubject());

        MedicalProfileResponse response =
                medicalProfileService.getMedicalProfile(userId);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Medical profile retrieved successfully",
                        response
                )
        );
    }
}