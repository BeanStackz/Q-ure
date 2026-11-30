package com.beanstack.qure.scheduling.api;

import com.beanstack.qure.common.response.ApiResponse;
import com.beanstack.qure.scheduling.api.dto.ScheduleExceptionRequest;
import com.beanstack.qure.scheduling.api.dto.ScheduleExceptionResponse;
import com.beanstack.qure.scheduling.application.DoctorScheduleExceptionService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/doctors/me/schedule-exceptions")
@PreAuthorize("hasRole('DOCTOR')")
public class DoctorScheduleExceptionController {

    private final DoctorScheduleExceptionService exceptionService;

    public DoctorScheduleExceptionController(
            DoctorScheduleExceptionService exceptionService
    ) {
        this.exceptionService = exceptionService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ScheduleExceptionResponse> createException(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ScheduleExceptionRequest request
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());

        ScheduleExceptionResponse response =
                exceptionService.createException(userId, request);

        return ApiResponse.success(
                "Schedule exception created successfully",
                response
        );
    }

    @GetMapping
    public ApiResponse<List<ScheduleExceptionResponse>> getExceptions(
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());

        List<ScheduleExceptionResponse> response =
                exceptionService.getExceptions(userId);

        return ApiResponse.success(
                "Schedule exceptions retrieved successfully",
                response
        );
    }

    @GetMapping("/range")
    public ApiResponse<List<ScheduleExceptionResponse>> getExceptionsBetween(
            @AuthenticationPrincipal Jwt jwt,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());

        List<ScheduleExceptionResponse> response =
                exceptionService.getExceptionsBetween(
                        userId,
                        startDate,
                        endDate
                );

        return ApiResponse.success(
                "Schedule exceptions retrieved successfully",
                response
        );
    }

    @PutMapping("/{exceptionId}")
    public ApiResponse<ScheduleExceptionResponse> updateException(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID exceptionId,
            @Valid @RequestBody ScheduleExceptionRequest request
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());

        ScheduleExceptionResponse response =
                exceptionService.updateException(
                        userId,
                        exceptionId,
                        request
                );

        return ApiResponse.success(
                "Schedule exception updated successfully",
                response
        );
    }

    @DeleteMapping("/{exceptionId}")
    public ApiResponse<Void> deactivateException(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID exceptionId
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());

        exceptionService.deactivateException(userId, exceptionId);

        return ApiResponse.success(
                "Schedule exception deactivated successfully",
                null
        );
    }
}