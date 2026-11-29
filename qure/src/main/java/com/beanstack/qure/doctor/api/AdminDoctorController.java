package com.beanstack.qure.doctor.api;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.beanstack.qure.common.response.ApiResponse;
import com.beanstack.qure.doctor.api.dto.DoctorProfileRequest;
import com.beanstack.qure.doctor.api.dto.DoctorProfileResponse;
import com.beanstack.qure.doctor.api.dto.DoctorProfileStatusRequest;
import com.beanstack.qure.doctor.application.DoctorProfileService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/admin/doctors")
@PreAuthorize("hasRole('ADMIN')")
public class AdminDoctorController {

    private final DoctorProfileService doctorProfileService;

    public AdminDoctorController(DoctorProfileService doctorProfileService) {
        this.doctorProfileService = doctorProfileService;
    }

    @PostMapping("/{doctorUserId}/profile")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<DoctorProfileResponse> createProfile(
            @PathVariable UUID doctorUserId,
            @Valid @RequestBody DoctorProfileRequest request) {

        return ApiResponse.success(
                "Doctor profile created successfully",
                doctorProfileService.createProfile(doctorUserId, request)
        );
    }

    @PutMapping("/{doctorUserId}/profile")
    public ApiResponse<DoctorProfileResponse> updateProfile(
            @PathVariable UUID doctorUserId,
            @Valid @RequestBody DoctorProfileRequest request) {

        return ApiResponse.success(
                "Doctor profile updated successfully",
                doctorProfileService.adminUpdateProfile(doctorUserId, request)
        );
    }

    @PatchMapping("/{doctorUserId}/profile/status")
    public ApiResponse<DoctorProfileResponse> updateProfileStatus(
            @PathVariable UUID doctorUserId,
            @Valid @RequestBody DoctorProfileStatusRequest request) {

        return ApiResponse.success(
                "Doctor profile status updated successfully",
                doctorProfileService.updateProfileStatus(
                        doctorUserId,
                        request.status()
                )
        );
    }
}