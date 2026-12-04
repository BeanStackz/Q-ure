package com.beanstack.qure.identity.api;

import java.util.UUID;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.beanstack.qure.common.response.ApiResponse;
import com.beanstack.qure.identity.api.dto.AuthResponse;
import com.beanstack.qure.identity.api.dto.ChangePasswordRequest;
import com.beanstack.qure.identity.api.dto.DoctorRegistrationRequest;
import com.beanstack.qure.identity.api.dto.LoginRequest;
import com.beanstack.qure.identity.api.dto.RefreshRequest;
import com.beanstack.qure.identity.api.dto.RegisterRequest;
import com.beanstack.qure.identity.application.AuthService;
import com.beanstack.qure.doctor.application.DoctorRegistrationService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(
        name = "Authentication",
        description = "Patient and doctor registration, sign-in, and session management."
)
public class AuthController {

    private final AuthService authService;
    private final DoctorRegistrationService doctorRegistrationService;

    public AuthController(
            AuthService authService,
            DoctorRegistrationService doctorRegistrationService
    ) {
        this.authService = authService;
        this.doctorRegistrationService = doctorRegistrationService;
    }

    @PostMapping("/register")
    @Operation(
            summary = "Register a patient",
            description = "Creates a patient account. The patient must verify the registered email before signing in.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Email and password for the new patient account.",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = RegisterRequest.class),
                            examples = @ExampleObject(value = "{\"email\":\"patient.demo@example.com\",\"password\":\"DemoPassw0rd!\"}")
                    )
            )
    )
    public ResponseEntity<?> register(
            @Valid @RequestBody RegisterRequest request
    ) {
        
        authService.registerPatient(request);

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(ApiResponse.success(
                    "Registration successful. Please verify your email.",
                    null
            ));
    }

    @PostMapping("/register/doctor")
    @Operation(
            summary = "Register a doctor",
            description = "Creates a doctor account and profile. The profile is automatically approved after email verification."
    )
    public ResponseEntity<?> registerDoctor(
            @Valid @RequestBody DoctorRegistrationRequest request
    ) {
        doctorRegistrationService.register(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        "Doctor registration successful. Please verify your email.",
                        null
                ));
    }

    @PostMapping("/login")
    @Operation(
            summary = "Sign in",
            description = "Authenticates a registered account and returns access and refresh tokens.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Account credentials.",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = LoginRequest.class),
                            examples = @ExampleObject(value = "{\"email\":\"patient.demo@example.com\",\"password\":\"DemoPassw0rd!\"}")
                    )
            )
    )
    public ResponseEntity<?> login(
            @Valid @RequestBody LoginRequest request
    ) {
        AuthResponse response =
                authService.login(request);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Login successful",
                        response
                )
        );
    }

    @PostMapping("/refresh")
    @Operation(
            summary = "Refresh access token",
            description = "Issues a new access token using a valid refresh token.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = RefreshRequest.class),
                            examples = @ExampleObject(value = "{\"refreshToken\":\"<refresh-token>\"}")
                    )
            )
    )
    public ResponseEntity<?> refresh(
            @Valid @RequestBody RefreshRequest request
    ) {
        AuthResponse response =
                authService.refresh(request.refreshToken());

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Token refreshed successfully",
                        response
                )
        );
    }

    @PostMapping("/logout")
    @Operation(
            summary = "Log out",
            description = "Revokes the supplied refresh token.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = RefreshRequest.class),
                            examples = @ExampleObject(value = "{\"refreshToken\":\"<refresh-token>\"}")
                    )
            )
    )
    public ResponseEntity<?> logout(
            @Valid @RequestBody RefreshRequest request
    ) {
        authService.logout(request.refreshToken());

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Logged out successfully",
                        null
                )
        );
    }

    @PostMapping("/logout-all")
    @Operation(
            summary = "Log out all sessions",
            description = "Revokes every refresh-token session belonging to the authenticated user."
    )
    public ResponseEntity<?> logoutAll(
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());

        authService.logoutAll(userId);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "All sessions revoked successfully",
                        null
                )
        );
    }

    @PostMapping("/change-password")
    @Operation(
            summary = "Change password",
            description = "Changes the authenticated user's password. The new password must be 12–72 characters.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ChangePasswordRequest.class),
                            examples = @ExampleObject(value = "{\"currentPassword\":\"CurrentPassw0rd!\",\"newPassword\":\"NewPassw0rd!2026\"}")
                    )
            )
    )
	public ResponseEntity<?> changePassword(
			@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody ChangePasswordRequest request
	) {

		UUID userId = UUID.fromString(jwt.getSubject());

		authService.changePassword(userId, request);

		return ResponseEntity.ok(
				ApiResponse.success(
						"Password changed successfully. Please login again.",
						null
				)
		);
	}
}