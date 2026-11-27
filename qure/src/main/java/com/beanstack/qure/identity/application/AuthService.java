package com.beanstack.qure.identity.application;

import java.net.http.HttpResponse;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.beanstack.qure.config.JwtService;
import com.beanstack.qure.identity.api.dto.AuthResponse;
import com.beanstack.qure.identity.api.dto.ChangePasswordRequest;
import com.beanstack.qure.identity.api.dto.LoginRequest;
import com.beanstack.qure.identity.api.dto.RegisterRequest;
import com.beanstack.qure.identity.domain.Role;
import com.beanstack.qure.identity.domain.User;
import com.beanstack.qure.identity.infrastructure.UserRepository;
import com.beanstack.qure.identity.application.EmailVerificationService;

@Service 
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
	private final EmailVerificationService emailVerificationService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            RefreshTokenService refreshTokenService,
			EmailVerificationService emailVerificationService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
        this.emailVerificationService = emailVerificationService;
    }

    @Transactional
    public ResponseEntity<?> registerPatient(RegisterRequest request) {

        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new IllegalArgumentException(
                    "An account with this email already exists"
            );
        }

        User user = new User(
                request.email().trim().toLowerCase(),
                passwordEncoder.encode(request.password()),
                Role.PATIENT
        );

        User savedUser = userRepository.save(user);
		
		emailVerificationService.sendVerificationEmail(savedUser);
        System.out.println("Verification email sent to: " + savedUser.getEmail());
        return ResponseEntity.status(201).body(Map.of("message", "Patient registered successfully now verify email"));
    }

    public AuthResponse login(LoginRequest request) {

        Authentication authentication =
                authenticationManager.authenticate(
                        new UsernamePasswordAuthenticationToken(
                                request.email(),
                                request.password()
                        )
                );

        User user = userRepository
                .findByEmailIgnoreCase(authentication.getName())
                .orElseThrow();

        return createAuthResponse(user);
    }

    private AuthResponse createAuthResponse(User user) {

        String accessToken =
                jwtService.generateAccessToken(user);

        String refreshToken =
                refreshTokenService.createToken(user);

        return new AuthResponse(
                user.getId(),
                user.getEmail(),
                user.getRole().name(),
                accessToken,
                refreshToken,
                "Bearer",
                900
        );
    }

    public AuthResponse refresh(String rawRefreshToken) {

        RefreshTokenService.RotatedToken rotated =
                refreshTokenService.rotate(rawRefreshToken);

        User user = rotated.user();

        String newAccessToken =
                jwtService.generateAccessToken(user);

        return new AuthResponse(
                user.getId(),
                user.getEmail(),
                user.getRole().name(),
                newAccessToken,
                rotated.refreshToken(),
                "Bearer",
                900
        );
    }

    @Transactional
	public void changePassword(
			UUID userId,
			ChangePasswordRequest request
	) {

		User user = userRepository.findById(userId)
				.orElseThrow(() ->
						new IllegalArgumentException("User not found")
				);

		if (!passwordEncoder.matches(
				request.currentPassword(),
				user.getPasswordHash()
		)) {
			throw new BadCredentialsException(
					"Current password is incorrect"
			);
		}

		if (passwordEncoder.matches(
				request.newPassword(),
				user.getPasswordHash()
		)) {
			throw new IllegalArgumentException(
					"New password must be different"
			);
		}

		user.changePassword(
				passwordEncoder.encode(request.newPassword())
		);

		userRepository.save(user);

		// Revoke all refresh-token sessions.
		refreshTokenService.revokeAll(userId);
	}

    public void logout(String refreshToken) {
        refreshTokenService.revoke(refreshToken);
    }

    public void logoutAll(UUID userId) {
        refreshTokenService.revokeAll(userId);
    }
}
