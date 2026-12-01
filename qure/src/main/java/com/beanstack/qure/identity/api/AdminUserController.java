package com.beanstack.qure.identity.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "Administration", description = "Administrative user provisioning.")
public class AdminUserController {

    private final AdminProvisioningService provisioningService;

    public AdminUserController(
            AdminProvisioningService provisioningService
    ) {
        this.provisioningService = provisioningService;
    }

    @PostMapping("/doctors")
    @Operation(
            summary = "Create doctor account",
            description = "Creates a doctor user account. An administrator must complete the doctor's profile separately.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = DoctorAccountRequest.class),
                            examples = @ExampleObject(value = "{\"email\":\"doctor.demo@example.com\"}")
                    )
            )
    )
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