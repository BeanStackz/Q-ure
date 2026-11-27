package com.beanstack.qure.identity.api;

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