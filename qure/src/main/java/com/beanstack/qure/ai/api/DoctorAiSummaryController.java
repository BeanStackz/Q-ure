package com.beanstack.qure.ai.api;

import com.beanstack.qure.ai.api.dto.AiSummaryGenerationResponse;
import com.beanstack.qure.ai.api.dto.AiSummaryReviewRequest;
import com.beanstack.qure.ai.application.AiSummaryQueryService;
import com.beanstack.qure.ai.application.AiSummaryReviewService;
import com.beanstack.qure.ai.application.ConsultationSummaryDraft;
import com.beanstack.qure.ai.application.ConsultationSummaryService;
import com.beanstack.qure.common.response.ApiResponse;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/doctors/me/consultations")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('ROLE_DOCTOR')")
public class DoctorAiSummaryController {

    private final ConsultationSummaryService summaryService;
    private final AiSummaryQueryService queryService;
    private final AiSummaryReviewService reviewService;

    @PostMapping("/{consultationId}/ai-summary")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<AiSummaryGenerationResponse> generateSummary(
            @PathVariable UUID consultationId,
            Authentication authentication
    ) {
        UUID doctorUserId = UUID.fromString(authentication.getName());

        ConsultationSummaryDraft draft =
                summaryService.generate(doctorUserId, consultationId);

        return ApiResponse.success(
                "AI summary generated",
                queryService.getConsultationSummary(
                        doctorUserId,
                        draft.generationId()
                )
        );
    }

    @GetMapping("/{consultationId}/ai-summary")
    public ApiResponse<AiSummaryGenerationResponse> getLatestSummary(
            @PathVariable UUID consultationId,
            Authentication authentication
    ) {
        UUID doctorUserId = UUID.fromString(authentication.getName());

        return ApiResponse.success(
                "AI summary retrieved",
                queryService.getLatestConsultationSummary(
                        doctorUserId,
                        consultationId
                )
        );
    }

    @GetMapping("/ai-summaries/{generationId}")
    public ApiResponse<AiSummaryGenerationResponse> getSummary(
            @PathVariable UUID generationId,
            Authentication authentication
    ) {
        UUID doctorUserId = UUID.fromString(authentication.getName());

        return ApiResponse.success(
                "AI summary retrieved",
                queryService.getConsultationSummary(
                        doctorUserId,
                        generationId
                )
        );
    }

    @PatchMapping("/ai-summaries/{generationId}/review")
	public ApiResponse<AiSummaryGenerationResponse> reviewSummary(
			@PathVariable UUID generationId,
			@Valid @RequestBody AiSummaryReviewRequest request,
			Authentication authentication
	) {
		UUID doctorUserId = UUID.fromString(authentication.getName());

		reviewService.review(
				doctorUserId,
				generationId,
				request
		);

		return ApiResponse.success(
				"AI summary review saved",
				queryService.getConsultationSummary(
						doctorUserId,
						generationId
				)
		);
	}
}