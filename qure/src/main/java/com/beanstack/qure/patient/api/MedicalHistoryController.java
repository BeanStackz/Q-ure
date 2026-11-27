package com.beanstack.qure.patient.api;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;

import com.beanstack.qure.common.response.ApiResponse;

import com.beanstack.qure.patient.api.dto.*;
import com.beanstack.qure.patient.application.MedicalHistoryService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/patients/me/medical-history")
@PreAuthorize("hasRole('PATIENT')")
public class MedicalHistoryController {

    private final MedicalHistoryService medicalHistoryService;

    public MedicalHistoryController(
            MedicalHistoryService medicalHistoryService
    ) {
        this.medicalHistoryService = medicalHistoryService;
    }

    private UUID getUserId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }

    // ---------------- ALLERGIES ----------------

    @PostMapping("/allergies")
    public ResponseEntity<ApiResponse<AllergyResponse>> createAllergy(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody AllergyRequest request
    ) {
        AllergyResponse response =
                medicalHistoryService.createAllergy(
                        getUserId(jwt), request
                );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        "Allergy added successfully", response
                ));
    }

    @GetMapping("/allergies")
    public ResponseEntity<ApiResponse<List<AllergyResponse>>> getAllergies(
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                "Allergies retrieved successfully",
                medicalHistoryService.getAllergies(getUserId(jwt))
        ));
    }

    @PutMapping("/allergies/{id}")
    public ResponseEntity<ApiResponse<AllergyResponse>> updateAllergy(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody AllergyRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                "Allergy updated successfully",
                medicalHistoryService.updateAllergy(
                        getUserId(jwt), id, request
                )
        ));
    }

    @DeleteMapping("/allergies/{id}")
    public ResponseEntity<ApiResponse<Void>> archiveAllergy(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id
    ) {
        medicalHistoryService.archiveAllergy(getUserId(jwt), id);

        return ResponseEntity.ok(ApiResponse.success(
                "Allergy archived successfully", null
        ));
    }

    // ---------------- CONDITIONS ----------------

    @PostMapping("/conditions")
    public ResponseEntity<ApiResponse<ConditionResponse>> createCondition(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ConditionRequest request
    ) {
        ConditionResponse response =
                medicalHistoryService.createCondition(
                        getUserId(jwt), request
                );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        "Medical condition added successfully", response
                ));
    }

    @GetMapping("/conditions")
    public ResponseEntity<ApiResponse<List<ConditionResponse>>> getConditions(
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                "Medical conditions retrieved successfully",
                medicalHistoryService.getConditions(getUserId(jwt))
        ));
    }

    @PutMapping("/conditions/{id}")
    public ResponseEntity<ApiResponse<ConditionResponse>> updateCondition(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody ConditionRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                "Medical condition updated successfully",
                medicalHistoryService.updateCondition(
                        getUserId(jwt), id, request
                )
        ));
    }

    @DeleteMapping("/conditions/{id}")
    public ResponseEntity<ApiResponse<Void>> archiveCondition(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id
    ) {
        medicalHistoryService.archiveCondition(getUserId(jwt), id);

        return ResponseEntity.ok(ApiResponse.success(
                "Medical condition archived successfully", null
        ));
    }

    // ---------------- MEDICATIONS ----------------

    @PostMapping("/medications")
    public ResponseEntity<ApiResponse<MedicationResponse>> createMedication(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody MedicationRequest request
    ) {
        MedicationResponse response =
                medicalHistoryService.createMedication(
                        getUserId(jwt), request
                );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        "Medication added successfully", response
                ));
    }

    @GetMapping("/medications")
    public ResponseEntity<ApiResponse<List<MedicationResponse>>> getMedications(
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                "Medications retrieved successfully",
                medicalHistoryService.getMedications(getUserId(jwt))
        ));
    }

    @PutMapping("/medications/{id}")
    public ResponseEntity<ApiResponse<MedicationResponse>> updateMedication(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody MedicationRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                "Medication updated successfully",
                medicalHistoryService.updateMedication(
                        getUserId(jwt), id, request
                )
        ));
    }

    @DeleteMapping("/medications/{id}")
    public ResponseEntity<ApiResponse<Void>> archiveMedication(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id
    ) {
        medicalHistoryService.archiveMedication(getUserId(jwt), id);

        return ResponseEntity.ok(ApiResponse.success(
                "Medication archived successfully", null
        ));
    }
}