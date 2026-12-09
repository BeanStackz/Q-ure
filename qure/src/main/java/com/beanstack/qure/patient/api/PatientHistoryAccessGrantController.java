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
import com.beanstack.qure.patient.api.dto.PatientHistoryAccessGrantRequest;
import com.beanstack.qure.patient.api.dto.PatientHistoryAccessGrantResponse;
import com.beanstack.qure.patient.application.PatientHistoryAccessGrantService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/patients/me/history-access-grants")
@PreAuthorize("hasRole('PATIENT')")
public class PatientHistoryAccessGrantController {

    private final PatientHistoryAccessGrantService grantService;

    public PatientHistoryAccessGrantController(
            PatientHistoryAccessGrantService grantService
    ) {
        this.grantService = grantService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<PatientHistoryAccessGrantResponse>>
    grantAccess(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody PatientHistoryAccessGrantRequest request
    ) {
        UUID patientUserId = UUID.fromString(jwt.getSubject());

        PatientHistoryAccessGrantResponse response =
                grantService.grantAccess(
                        patientUserId,
                        request.doctorProfileId(),
                        request.accepted()
                );

        return ResponseEntity.status(HttpStatus.CREATED).body(
                ApiResponse.success(
                        "Patient history access granted successfully",
                        response
                )
        );
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<PatientHistoryAccessGrantResponse>>>
    getMyGrants(
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID patientUserId = UUID.fromString(jwt.getSubject());

        List<PatientHistoryAccessGrantResponse> response =
                grantService.getMyGrants(patientUserId);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Patient history access grants retrieved successfully",
                        response
                )
        );
    }

    @DeleteMapping("/{grantId}")
    public ResponseEntity<Void> revokeAccess(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID grantId
    ) {
        UUID patientUserId = UUID.fromString(jwt.getSubject());

        grantService.revokeAccess(patientUserId, grantId);

        return ResponseEntity.noContent().build();
    }
}