package com.beanstack.qure.queue.api;

import com.beanstack.qure.common.response.ApiResponse;
import com.beanstack.qure.queue.api.dto.DoctorDailyQueueResponse;
import com.beanstack.qure.queue.api.dto.DoctorQueueEntryResponse;
import com.beanstack.qure.queue.api.dto.DoctorQueueStatisticsResponse;
import com.beanstack.qure.queue.application.DoctorQueueQueryService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/doctors/me/queue")
@PreAuthorize("hasRole('DOCTOR')")
public class DoctorQueueController {

    private final DoctorQueueQueryService queueQueryService;

    public DoctorQueueController(
            DoctorQueueQueryService queueQueryService
    ) {
        this.queueQueryService = queueQueryService;
    }

    // Get today's complete queue.
    @GetMapping("/today")
    public ResponseEntity<ApiResponse<DoctorDailyQueueResponse>>
    getTodayQueue(
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(
                ApiResponse.success(
                    "Today's queue retrieved successfully",
                        queueQueryService.getTodayQueue(
                                doctorUserId(jwt)
                        )
                )
        );
    }

    // Get queue for a specific date.
    @GetMapping
    public ResponseEntity<ApiResponse<DoctorDailyQueueResponse>>
    getQueueByDate(
            @RequestParam LocalDate date,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(
                ApiResponse.success(
                    "Queue for " + date + " retrieved successfully",
                        queueQueryService.getQueueByDate(
                                doctorUserId(jwt),
                                date
                        )
                )
        );
    }

    // Get all waiting patients for today.
    @GetMapping("/today/waiting")
    public ResponseEntity<ApiResponse<List<DoctorQueueEntryResponse>>>
    getWaitingPatients(
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(
                ApiResponse.success(
                        "Today's waiting patients retrieved successfully",  
                        queueQueryService.getWaitingPatients(
                                doctorUserId(jwt)
                        )
                )
        );
    }

    // Get the patient currently in consultation.
    @GetMapping("/today/current")
    public ResponseEntity<ApiResponse<DoctorQueueEntryResponse>>
    getCurrentPatient(
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(
                ApiResponse.success(
                        "Current patient retrieved successfully",
                        queueQueryService.getCurrentPatient(
                                doctorUserId(jwt)
                        )
                )
        );
    }

    // Get today's queue statistics.
    @GetMapping("/today/statistics")
    public ResponseEntity<ApiResponse<DoctorQueueStatisticsResponse>>
    getTodayStatistics(
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(
                ApiResponse.success(
                        "Today's queue statistics retrieved successfully",
                        queueQueryService.getTodayStatistics(
                                doctorUserId(jwt)
                        )
                )
        );
    }

    // Get a particular queue entry.
    @GetMapping("/today/entries/{entryId}")
    public ResponseEntity<ApiResponse<DoctorQueueEntryResponse>>
    getQueueEntry(
            @PathVariable UUID entryId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(
                ApiResponse.success(
                        "Queue entry retrieved successfully",
                        queueQueryService.getQueueEntry(
                                doctorUserId(jwt),
                                entryId
                        )
                )
        );
    }

    private UUID doctorUserId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}