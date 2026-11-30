package com.beanstack.qure.doctor.api;

import com.beanstack.qure.common.response.ApiResponse;
import com.beanstack.qure.doctor.api.dto.DoctorAvailableSlotResponse;
import com.beanstack.qure.doctor.api.dto.DoctorDailyAvailabilityResponse;
import com.beanstack.qure.doctor.application.DoctorAvailabilityService;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/doctors")
public class DoctorAvailabilityController {

    private final DoctorAvailabilityService availabilityService;

    public DoctorAvailabilityController(
            DoctorAvailabilityService availabilityService
    ) {
        this.availabilityService = availabilityService;
    }

    @GetMapping("/{doctorProfileId}/availability")
    @PreAuthorize("hasRole('PATIENT')")
    public ApiResponse<List<DoctorAvailableSlotResponse>> getAvailability(
            @PathVariable UUID doctorProfileId,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date
    ) {
        return ApiResponse.success(
                "Doctor availability retrieved successfully",
                availabilityService.getAvailableSlots(doctorProfileId, date)
        );
    }
    @GetMapping("/{doctorProfileId}/availability/range")
    @PreAuthorize("hasRole('PATIENT')")
    public ApiResponse<List<DoctorDailyAvailabilityResponse>> getAvailabilityRange(
            @PathVariable UUID doctorProfileId,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate
    ) {
        return ApiResponse.success(
                "Doctor availability range retrieved successfully",
                availabilityService.getAvailabilityRange(
                        doctorProfileId,
                        startDate,
                        endDate
                )
        );
    }
}