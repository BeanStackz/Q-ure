package com.beanstack.qure.doctor.api;

import java.util.UUID;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import org.springframework.security.oauth2.jwt.Jwt;

import com.beanstack.qure.common.response.ApiResponse;
import com.beanstack.qure.doctor.api.dto.DoctorProfileRequest;
import com.beanstack.qure.doctor.api.dto.DoctorProfileResponse;
import com.beanstack.qure.doctor.application.DoctorProfileService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/doctors/me")
@PreAuthorize("hasRole('DOCTOR')")
public class DoctorController {

    private final DoctorProfileService doctorProfileService;

    public DoctorController(DoctorProfileService doctorProfileService) {
        this.doctorProfileService = doctorProfileService;
    }

    @GetMapping("/profile")
    public ApiResponse<DoctorProfileResponse> getOwnProfile(
            @AuthenticationPrincipal Jwt jwt) {

        UUID doctorUserId = UUID.fromString(jwt.getSubject());

        return ApiResponse.success(
                "Doctor profile retrieved successfully",
                doctorProfileService.getOwnProfile(doctorUserId)
        );
    }

    @PutMapping("/profile")
    public ApiResponse<DoctorProfileResponse> updateOwnProfile(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody DoctorProfileRequest request) {

        UUID doctorUserId = UUID.fromString(jwt.getSubject());

        return ApiResponse.success(
                "Doctor profile submitted for review",
                doctorProfileService.updateOwnProfile(doctorUserId, request)
        );
    }
}