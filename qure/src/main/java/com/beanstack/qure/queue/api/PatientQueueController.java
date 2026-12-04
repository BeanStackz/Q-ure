package com.beanstack.qure.queue.api;

import com.beanstack.qure.common.response.ApiResponse;
import com.beanstack.qure.queue.api.dto.PatientQueueStatusResponse;
import com.beanstack.qure.queue.application.PatientQueueQueryService;
import com.beanstack.qure.queue.application.PatientQueueSubscriptionService;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/patients/me/appointments")
@RequiredArgsConstructor
@PreAuthorize("hasRole('PATIENT')")
public class PatientQueueController {

    private final PatientQueueQueryService patientQueueQueryService;
    private final PatientQueueSubscriptionService subscriptionService;

    @GetMapping("/{appointmentId}/queue")
    public ResponseEntity<ApiResponse<PatientQueueStatusResponse>> getQueueStatus(
            @PathVariable UUID appointmentId,
            @AuthenticationPrincipal Jwt jwt
    ) {

        PatientQueueStatusResponse response =
                patientQueueQueryService.getQueueStatus(
                        UUID.fromString(jwt.getSubject()),
                        appointmentId
                );

        return ResponseEntity.ok(
                ApiResponse.success("Queue status retrieved successfully", response)
        );
    }


	@GetMapping(
			value = "/{appointmentId}/queue/events",
			produces = MediaType.TEXT_EVENT_STREAM_VALUE
	)
	public ResponseEntity<SseEmitter> subscribeToQueueEvents(
			@PathVariable UUID appointmentId,
			@AuthenticationPrincipal Jwt jwt
	) {
		SseEmitter emitter = subscriptionService.subscribe(
				UUID.fromString(jwt.getSubject()),
				appointmentId
		);

		return ResponseEntity.ok()
				.contentType(MediaType.TEXT_EVENT_STREAM)
				.header(HttpHeaders.CACHE_CONTROL, "no-cache")
				.header("X-Accel-Buffering", "no")
				.body(emitter);
	}

}