package com.beanstack.qure.queue.api;

import com.beanstack.qure.common.response.ApiResponse;
import com.beanstack.qure.queue.api.dto.PatientQueueStatusResponse;
import com.beanstack.qure.queue.application.PatientQueueQueryService;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/patients/me/appointments")
@RequiredArgsConstructor
@PreAuthorize("hasRole('PATIENT')")
public class PatientQueueController {

    private final PatientQueueQueryService patientQueueQueryService;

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
}