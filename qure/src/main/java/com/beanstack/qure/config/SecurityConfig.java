package com.beanstack.qure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration 
@EnableMethodSecurity 
public class SecurityConfig {
    
    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http
    ) throws Exception {

        JwtGrantedAuthoritiesConverter roleConverter = new JwtGrantedAuthoritiesConverter();

        roleConverter.setAuthoritiesClaimName("role");
        roleConverter.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter jwtConverter =
                new JwtAuthenticationConverter();

        jwtConverter.setJwtGrantedAuthoritiesConverter(jwt -> {

            var authorities = new java.util.ArrayList<>(
                    roleConverter.convert(jwt)
            );

            Boolean mustChange =
                    jwt.getClaim("pwd_change_required");

            if (Boolean.TRUE.equals(mustChange)) {
                authorities.add(
                        new SimpleGrantedAuthority(
                                "PWD_CHANGE_REQUIRED"
                        )
                );
            }

            return authorities;
        });

        http
            .csrf(csrf -> csrf.disable())

            .formLogin(form -> form.disable())
            .httpBasic(basic -> basic.disable())

            .sessionManagement(session ->
                session.sessionCreationPolicy(
                    SessionCreationPolicy.STATELESS
                )
            )

            .authorizeHttpRequests(auth -> auth

                .requestMatchers(
                    "/swagger-ui.html",
                    "/swagger-ui/**",
                    "/v3/api-docs/**",
                    "/v3/api-docs.yaml"
                ).permitAll()

                .requestMatchers(
                    "/api/v1/auth/register",
                    "/api/v1/auth/register/doctor",
                    "/api/v1/auth/login",
                    "/api/v1/auth/refresh",
                    "/api/v1/auth/logout",
                    "/api/v1/auth/verify-email",
                    "/api/v1/auth/resend-verification",
                    "/api/v1/auth/forgot-password",
                    "/api/v1/auth/reset-password",
                    "/actuator/health"
                ).permitAll()

                .requestMatchers(
                    "/api/v1/auth/change-password",
                    "/api/v1/auth/logout-all"
                ).authenticated()

                .requestMatchers(
                    "/api/v1/doctors/me/consultations/*/ai-summary",
                    "/api/v1/doctors/me/consultations/ai-summaries/**",
                    "/api/v1/doctors/me/patients/*/ai-history-summary"
                )
                .access((authentication, context) ->
                    new AuthorizationDecision(
                        isAuthorized(authentication.get(), "DOCTOR")
                    )
                )

                .requestMatchers("/api/v1/admin/**")
                    .hasRole("ADMIN")
                .requestMatchers(
                        "/actuator/metrics",
                        "/actuator/metrics/**"
                )
                .hasRole("ADMIN")

                .anyRequest().access((authentication, context) ->
                    new AuthorizationDecision(
                        isAuthorized(authentication.get(), null)
                    )
                )
            )

            .oauth2ResourceServer(oauth2 ->
                oauth2.jwt(jwt ->
                    jwt.jwtAuthenticationConverter(jwtConverter)
                )
            );

        return http.build();
    }

    private static boolean isAuthorized(
            Authentication authentication,
            String requiredRole
    ) {
        boolean mustChangePassword =
                authentication.getAuthorities().stream()
                        .anyMatch(authority ->
                                authority.getAuthority()
                                        .equals("PWD_CHANGE_REQUIRED")
                        );

        boolean hasRequiredRole = requiredRole == null
                || authentication.getAuthorities().stream()
                        .anyMatch(authority ->
                                authority.getAuthority()
                                        .equals("ROLE_" + requiredRole)
                        );

        return authentication.isAuthenticated()
                && !mustChangePassword
                && hasRequiredRole;
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration configuration
    ) throws Exception {
        return configuration.getAuthenticationManager();
    }
}
