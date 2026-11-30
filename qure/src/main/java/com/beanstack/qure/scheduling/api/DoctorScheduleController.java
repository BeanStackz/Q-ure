package com.beanstack.qure.scheduling.api;

import com.beanstack.qure.common.response.ApiResponse;
import com.beanstack.qure.scheduling.api.dto.WeeklyScheduleRequest;
import com.beanstack.qure.scheduling.api.dto.WeeklyScheduleResponse;
import com.beanstack.qure.scheduling.application.DoctorScheduleService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/doctors/me/schedules")
@PreAuthorize("hasRole('DOCTOR')")
public class DoctorScheduleController {

    private final DoctorScheduleService doctorScheduleService;

    public DoctorScheduleController(
            DoctorScheduleService doctorScheduleService
    ) {
        this.doctorScheduleService = doctorScheduleService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<WeeklyScheduleResponse> createSchedule(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody WeeklyScheduleRequest request
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());

        WeeklyScheduleResponse response =
                doctorScheduleService.createSchedule(userId, request);

        return ApiResponse.success(
                "Weekly schedule created successfully",
                response
        );
    }

    @GetMapping
    public ApiResponse<List<WeeklyScheduleResponse>> getSchedules(
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());

        List<WeeklyScheduleResponse> response =
                doctorScheduleService.getSchedules(userId);

        return ApiResponse.success(
                "Weekly schedules retrieved successfully",
                response
        );
    }

    @PutMapping("/{scheduleId}")
    public ApiResponse<WeeklyScheduleResponse> updateSchedule(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID scheduleId,
            @Valid @RequestBody WeeklyScheduleRequest request
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());

        WeeklyScheduleResponse response =
                doctorScheduleService.updateSchedule(
                        userId,
                        scheduleId,
                        request
                );

        return ApiResponse.success(
                "Weekly schedule updated successfully",
                response
        );
    }

    @DeleteMapping("/{scheduleId}")
    public ApiResponse<Void> deactivateSchedule(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID scheduleId
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());

        doctorScheduleService.deactivateSchedule(userId, scheduleId);

        return ApiResponse.success(
                "Weekly schedule deactivated successfully",
                null
        );
    }
}