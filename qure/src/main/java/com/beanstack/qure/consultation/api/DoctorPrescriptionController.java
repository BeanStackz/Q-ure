package com.beanstack.qure.consultation.api;

import com.beanstack.qure.common.response.ApiResponse;
import com.beanstack.qure.consultation.api.dto.PrescriptionItemRequest;
import com.beanstack.qure.consultation.api.dto.PrescriptionResponse;
import com.beanstack.qure.consultation.application.PrescriptionService;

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
public class DoctorPrescriptionController {

    private final PrescriptionService prescriptionService;

    public DoctorPrescriptionController(
            PrescriptionService prescriptionService
    ) {
        this.prescriptionService = prescriptionService;
    }

    @PostMapping("/{consultationId}/prescription")
    public ResponseEntity<ApiResponse<PrescriptionResponse>> createDraft(
            @PathVariable UUID consultationId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        PrescriptionResponse response =
                prescriptionService.createDraft(
                        doctorUserId(jwt),
                        consultationId
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Prescription draft created successfully",
                        response
                )
        );
    }

    @GetMapping("/{consultationId}/prescription")
    public ResponseEntity<ApiResponse<PrescriptionResponse>> getPrescription(
            @PathVariable UUID consultationId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        PrescriptionResponse response =
                prescriptionService.getPrescription(
                        doctorUserId(jwt),
                        consultationId
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Prescription retrieved successfully",
                        response
                )
        );
    }

    @PostMapping("/{consultationId}/prescription/items")
    public ResponseEntity<ApiResponse<PrescriptionResponse>> addItem(
            @PathVariable UUID consultationId,
            @Valid @RequestBody PrescriptionItemRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        PrescriptionResponse response =
                prescriptionService.addItem(
                        doctorUserId(jwt),
                        consultationId,
                        request
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Medicine added to prescription successfully",
                        response
                )
        );
    }

    @PutMapping("/{consultationId}/prescription/items/{itemId}")
    public ResponseEntity<ApiResponse<PrescriptionResponse>> updateItem(
            @PathVariable UUID consultationId,
            @PathVariable UUID itemId,
            @Valid @RequestBody PrescriptionItemRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        PrescriptionResponse response =
                prescriptionService.updateItem(
                        doctorUserId(jwt),
                        consultationId,
                        itemId,
                        request
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Prescription item updated successfully",
                        response
                )
        );
    }

    @DeleteMapping("/{consultationId}/prescription/items/{itemId}")
    public ResponseEntity<ApiResponse<PrescriptionResponse>> removeItem(
            @PathVariable UUID consultationId,
            @PathVariable UUID itemId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        PrescriptionResponse response =
                prescriptionService.removeItem(
                        doctorUserId(jwt),
                        consultationId,
                        itemId
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Prescription item removed successfully",
                        response
                )
        );
    }

    @PostMapping("/{consultationId}/prescription/finalize")
    public ResponseEntity<ApiResponse<PrescriptionResponse>> finalizePrescription(
            @PathVariable UUID consultationId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        PrescriptionResponse response =
                prescriptionService.finalizePrescription(
                        doctorUserId(jwt),
                        consultationId
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Prescription finalized successfully",
                        response
                )
        );
    }

    private UUID doctorUserId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}