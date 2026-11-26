package com.beanstack.qure.identity.api;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.beanstack.qure.common.response.ApiResponse;
import com.beanstack.qure.identity.api.dto.DoctorAccountRequest;
import com.beanstack.qure.identity.api.dto.DoctorAccountResponse;
import com.beanstack.qure.identity.application.AdminProvisioningService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private final AdminProvisioningService provisioningService;

    public AdminUserController(
            AdminProvisioningService provisioningService
    ) {
        this.provisioningService = provisioningService;
    }

    @PostMapping("/doctors")
    public ResponseEntity<?> createDoctorAccount(
            @Valid @RequestBody DoctorAccountRequest request
    ) {

        DoctorAccountResponse response =
                provisioningService.createDoctorAccount(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                        ApiResponse.success(
                                "Doctor account created successfully",
                                response
                        )
                );
    }
}