
package com.beanstack.qure.consultation.api;

import com.beanstack.qure.common.response.ApiResponse;
import com.beanstack.qure.consultation.api.dto.ClinicalNoteRequest;
import com.beanstack.qure.consultation.api.dto.ClinicalNoteResponse;
import com.beanstack.qure.consultation.api.dto.ClinicalRecordAmendmentRequest;
import com.beanstack.qure.consultation.api.dto.ClinicalRecordAmendmentResponse;
import com.beanstack.qure.consultation.api.dto.ClinicalRecordResponse;
import com.beanstack.qure.consultation.api.dto.ConsultationDiagnosisRequest;
import com.beanstack.qure.consultation.api.dto.ConsultationDiagnosisResponse;
import com.beanstack.qure.consultation.application.ClinicalRecordAmendmentService;
import com.beanstack.qure.consultation.application.ClinicalRecordService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/doctors/me/consultations")
@PreAuthorize("hasRole('DOCTOR')")
public class DoctorClinicalRecordController {

    private final ClinicalRecordService clinicalRecordService;
    private final ClinicalRecordAmendmentService amendmentService;

    public DoctorClinicalRecordController(
            ClinicalRecordService clinicalRecordService,
            ClinicalRecordAmendmentService amendmentService
    ) {
        this.clinicalRecordService = clinicalRecordService;
        this.amendmentService = amendmentService;
    }

    @PutMapping("/{consultationId}/clinical-note")
    public ResponseEntity<ApiResponse<ClinicalNoteResponse>>
    saveClinicalNote(
            @PathVariable UUID consultationId,
            @Valid @RequestBody ClinicalNoteRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        ClinicalNoteResponse response =
                clinicalRecordService.saveClinicalNote(
                        doctorUserId(jwt),
                        consultationId,
                        request
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Clinical note saved successfully",
                        response
                )
        );
    }

    @PostMapping("/{consultationId}/diagnoses")
    public ResponseEntity<ApiResponse<ConsultationDiagnosisResponse>>
    addDiagnosis(
            @PathVariable UUID consultationId,
            @Valid @RequestBody ConsultationDiagnosisRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        ConsultationDiagnosisResponse response =
                clinicalRecordService.addDiagnosis(
                        doctorUserId(jwt),
                        consultationId,
                        request
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Diagnosis added successfully",
                        response
                )
        );
    }

    @GetMapping("/{consultationId}/clinical-records")
    public ResponseEntity<ApiResponse<ClinicalRecordResponse>>
    getClinicalRecords(
            @PathVariable UUID consultationId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        ClinicalRecordResponse response =
                clinicalRecordService.getClinicalRecords(
                        doctorUserId(jwt),
                        consultationId
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Clinical records retrieved successfully",
                        response
                )
        );
    }

    @PostMapping("/{consultationId}/amendments")
	public ResponseEntity<ApiResponse<ClinicalRecordAmendmentResponse>>
	createAmendment(
			@PathVariable UUID consultationId,
			@Valid @RequestBody ClinicalRecordAmendmentRequest request,
			@AuthenticationPrincipal Jwt jwt
	) {
		ClinicalRecordAmendmentResponse response =
				amendmentService.createAmendment(
						doctorUserId(jwt),
						consultationId,
						request
				);

		return ResponseEntity.status(201).body(
				ApiResponse.success(
						"Clinical record amendment created successfully",
						response
				)
		);
	}

	@GetMapping("/{consultationId}/amendments")
	public ResponseEntity<ApiResponse<List<ClinicalRecordAmendmentResponse>>>
	getAmendments(
			@PathVariable UUID consultationId,
			@AuthenticationPrincipal Jwt jwt
	) {
		List<ClinicalRecordAmendmentResponse> response =
				amendmentService.getAmendments(
						doctorUserId(jwt),
						consultationId
				);

		return ResponseEntity.ok(
				ApiResponse.success(
						"Clinical record amendments retrieved successfully",
						response
				)
		);
	}

    private UUID doctorUserId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }


}
