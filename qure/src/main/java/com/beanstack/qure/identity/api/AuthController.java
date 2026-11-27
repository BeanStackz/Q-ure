package com.beanstack.qure.identity.api;

import java.util.UUID;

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
import com.beanstack.qure.identity.api.dto.LoginRequest;
import com.beanstack.qure.identity.api.dto.RefreshRequest;
import com.beanstack.qure.identity.api.dto.RegisterRequest;
import com.beanstack.qure.identity.application.AuthService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(
            @Valid @RequestBody RegisterRequest request
    ) {
        AuthResponse response =
                authService.registerPatient(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        "Registration successful",
                        response
                ));
    }

    @PostMapping("/login")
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