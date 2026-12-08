package com.beanstack.qure.notification.api;

import com.beanstack.qure.common.response.ApiResponse;

import com.beanstack.qure.notification.api.dto.NotificationAttemptResponse;
import com.beanstack.qure.notification.api.dto.NotificationDetailResponse;
import com.beanstack.qure.notification.api.dto.NotificationSummaryResponse;

import com.beanstack.qure.notification.application.NotificationHistoryService;
import com.beanstack.qure.notification.application.NotificationManualRetryService;
import com.beanstack.qure.notification.domain.NotificationStatus;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;

import org.springframework.format.annotation.DateTimeFormat;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;

import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/notifications")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(
        name = "Admin Notifications",
        description = "Administrative notification history and delivery tracking"
)
public class AdminNotificationController {

    private final NotificationHistoryService historyService;
    private final NotificationManualRetryService manualRetryService;

    @GetMapping
    @Operation(summary = "Search notification history")
    public ResponseEntity<ApiResponse<Page<NotificationSummaryResponse>>> search(
            @RequestParam(required = false) NotificationStatus status,
            @RequestParam(required = false) String eventType,
            @RequestParam(required = false) String recipient,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            OffsetDateTime from,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            OffsetDateTime to,

            @PageableDefault(
                    size = 20,
                    sort = "createdAt",
                    direction = Sort.Direction.DESC
            )
            Pageable pageable
    ) {

        Page<NotificationSummaryResponse> result =
                historyService.search(
                        status,
                        eventType,
                        recipient,
                        from,
                        to,
                        pageable
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Notification history retrieved successfully",
                        result
                )
        );
    }

    @GetMapping("/{notificationId}")
    @Operation(summary = "Get notification details")
    public ResponseEntity<ApiResponse<NotificationDetailResponse>> getDetails(
            @PathVariable UUID notificationId
    ) {

        NotificationDetailResponse result =
                historyService.getDetails(notificationId);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Notification details retrieved successfully",
                        result
                )
        );
    }

    @GetMapping("/{notificationId}/attempts")
    @Operation(summary = "Get notification delivery attempts")
    public ResponseEntity<ApiResponse<List<NotificationAttemptResponse>>> getAttempts(
            @PathVariable UUID notificationId
    ) {

        List<NotificationAttemptResponse> result =
                historyService.getAttempts(notificationId);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Notification delivery attempts retrieved successfully",
                        result
                )
        );
    }

    @GetMapping("/failed")
    @Operation(summary = "Get failed notifications")
    public ResponseEntity<ApiResponse<Page<NotificationSummaryResponse>>> getFailed(
            @RequestParam(required = false) String eventType,
            @RequestParam(required = false) String recipient,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            OffsetDateTime from,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            OffsetDateTime to,

            @PageableDefault(
                    size = 20,
                    sort = "createdAt",
                    direction = Sort.Direction.DESC
            )
            Pageable pageable
    ) {

        Page<NotificationSummaryResponse> result =
                historyService.search(
                        NotificationStatus.FAILED,
                        eventType,
                        recipient,
                        from,
                        to,
                        pageable
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Failed notifications retrieved successfully",
                        result
                )
        );
    }

    @PostMapping("/{notificationId}/retry")
    @Operation(summary = "Manually retry a failed notification")
    public ResponseEntity<ApiResponse<NotificationDetailResponse>> retry(
            @PathVariable UUID notificationId
    ) {

        manualRetryService.retry(notificationId);

        NotificationDetailResponse result =
                historyService.getDetails(notificationId);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Notification queued for manual retry",
                        result
                )
        );
    }
}