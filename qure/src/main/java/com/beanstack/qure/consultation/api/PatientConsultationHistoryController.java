
package com.beanstack.qure.consultation.api;

import com.beanstack.qure.common.response.ApiResponse;
import com.beanstack.qure.consultation.api.dto.PatientConsultationDetailResponse;
import com.beanstack.qure.consultation.api.dto.PatientConsultationHistoryPageResponse;
import com.beanstack.qure.consultation.application.PatientConsultationHistoryService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/patients/me/consultations")
@PreAuthorize("hasRole('PATIENT')")
public class PatientConsultationHistoryController {

    private final PatientConsultationHistoryService historyService;

    public PatientConsultationHistoryController(
            PatientConsultationHistoryService historyService
    ) {
        this.historyService = historyService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PatientConsultationHistoryPageResponse>>
    getConsultationHistory(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal Jwt jwt
    ) {
        PatientConsultationHistoryPageResponse response =
                historyService.getHistory(
                        patientUserId(jwt),
                        page,
                        size
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Consultation history retrieved successfully",
                        response
                )
        );
    }

    @GetMapping("/{consultationId}")
    public ResponseEntity<ApiResponse<PatientConsultationDetailResponse>>
    getConsultationDetails(
            @PathVariable UUID consultationId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        PatientConsultationDetailResponse response =
                historyService.getConsultationDetails(
                        patientUserId(jwt),
                        consultationId
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Consultation details retrieved successfully",
                        response
                )
        );
    }

    private UUID patientUserId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
