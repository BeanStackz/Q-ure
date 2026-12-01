package com.beanstack.qure.identity.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.beanstack.qure.common.response.ApiResponse;
import com.beanstack.qure.identity.api.dto.ForgotPasswordRequest;
import com.beanstack.qure.identity.api.dto.ResendVerificationRequest;
import com.beanstack.qure.identity.api.dto.ResetPasswordRequest;
import com.beanstack.qure.identity.api.dto.VerifyEmailRequest;
import com.beanstack.qure.identity.application.EmailVerificationService;
import com.beanstack.qure.identity.application.PasswordResetService;
import com.beanstack.qure.identity.domain.User;
import com.beanstack.qure.identity.infrastructure.UserRepository;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "Email verification and password recovery.")
public class IdentityEmailController {

    private final EmailVerificationService verificationService;
    private final PasswordResetService passwordResetService;
    private final UserRepository userRepository;

    public IdentityEmailController(
            EmailVerificationService verificationService,
            PasswordResetService passwordResetService,
            UserRepository userRepository
    ) {
        this.verificationService = verificationService;
        this.passwordResetService = passwordResetService;
        this.userRepository = userRepository;
    }

    @PostMapping("/verify-email")
    @Operation(
            summary = "Verify email address",
            description = "Verifies a patient's email using the token delivered by email.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = VerifyEmailRequest.class),
                            examples = @ExampleObject(value = "{\"token\":\"<email-verification-token>\"}")
                    )
            )
    )
    public ResponseEntity<?> verifyEmail(
            @Valid @RequestBody VerifyEmailRequest request
    ) {
        verificationService.verifyEmail(request.token());

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Email verified successfully",
                        null
                )
        );
    }

    @PostMapping("/resend-verification")
    @Operation(
            summary = "Resend verification email",
            description = "Requests another verification email for the supplied account address.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ResendVerificationRequest.class),
                            examples = @ExampleObject(value = "{\"email\":\"patient.demo@example.com\"}")
                    )
            )
    )
    public ResponseEntity<?> resendVerification(
            @Valid @RequestBody ResendVerificationRequest request
    ) {
        userRepository.findByEmailIgnoreCase(request.email())
                .filter(User::isActive)
                .ifPresent(verificationService::sendVerificationEmail);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "If the account requires verification, an email will be sent",
                        null
                )
        );
    }

    @PostMapping("/forgot-password")
    @Operation(
            summary = "Request password reset",
            description = "Requests password-reset instructions for the supplied account address.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ForgotPasswordRequest.class),
                            examples = @ExampleObject(value = "{\"email\":\"patient.demo@example.com\"}")
                    )
            )
    )
    public ResponseEntity<?> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request
    ) {
        passwordResetService.requestPasswordReset(request.email());

        return ResponseEntity.ok(
                ApiResponse.success(
                        "If an account exists, password reset instructions will be sent",
                        null
                )
        );
    }

    @PostMapping("/reset-password")
    @Operation(
            summary = "Reset password",
            description = "Sets a new password using a valid password-reset token. The password must be 12–72 characters.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ResetPasswordRequest.class),
                            examples = @ExampleObject(value = "{\"token\":\"<password-reset-token>\",\"newPassword\":\"NewPassw0rd!2026\"}")
                    )
            )
    )
    public ResponseEntity<?> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request
    ) {
        passwordResetService.resetPassword(
                request.token(),
                request.newPassword()
        );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Password reset successfully. Please log in again.",
                        null
                )
        );
    }
}