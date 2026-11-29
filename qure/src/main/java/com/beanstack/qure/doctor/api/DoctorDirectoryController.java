package com.beanstack.qure.doctor.api;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.beanstack.qure.common.response.ApiResponse;
import com.beanstack.qure.doctor.api.dto.DoctorDirectoryResponse;
import com.beanstack.qure.doctor.application.DoctorDirectoryService;

@RestController
@RequestMapping("/api/v1/doctors")
@PreAuthorize("hasRole('PATIENT')")
public class DoctorDirectoryController {

    private final DoctorDirectoryService doctorDirectoryService;

    public DoctorDirectoryController(
            DoctorDirectoryService doctorDirectoryService) {
        this.doctorDirectoryService = doctorDirectoryService;
    }

    @GetMapping
    public ApiResponse<DoctorDirectoryResponse> getDoctors(
            @RequestParam(required = false) String specialization,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        DoctorDirectoryResponse response =
                doctorDirectoryService.searchDoctors(
                        specialization,
                        department,
                        search,
                        page,
                        size
                );

        return ApiResponse.success(
                "Doctor directory retrieved successfully",
                response
        );
    }
}