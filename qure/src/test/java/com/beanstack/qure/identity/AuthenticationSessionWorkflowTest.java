package com.beanstack.qure.identity;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import com.beanstack.qure.identity.api.dto.ChangePasswordRequest;
import com.beanstack.qure.identity.api.dto.ForgotPasswordRequest;
import com.beanstack.qure.identity.api.dto.LoginRequest;
import com.beanstack.qure.identity.api.dto.RefreshRequest;
import com.beanstack.qure.identity.api.dto.ResetPasswordRequest;
import com.beanstack.qure.identity.domain.Role;
import com.beanstack.qure.identity.domain.User;
import com.beanstack.qure.identity.infrastructure.UserRepository;
import com.beanstack.qure.notification.provider.EmailMessage;
import com.beanstack.qure.notification.provider.EmailProvider;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"test", "workflow-persistent"})
class AuthenticationSessionWorkflowTest {

    private static final String PASSWORD = "Workflow-Test-123!";
    private static final String CHANGED_PASSWORD = "Workflow-Test-456!";
    private static final String RESET_PASSWORD = "Workflow-Test-789!";
    private static final String AUTH_PATH = "/api/v1/auth";
    private static final Pattern RESET_TOKEN_PATTERN =
            Pattern.compile("token=([A-Za-z0-9_-]+)");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UserRepository userRepository;

    @MockitoBean
    private EmailProvider emailProvider;

    @BeforeEach
    void configureEmailProvider() {
        when(emailProvider.send(any(EmailMessage.class)))
                .thenReturn("workflow-email-id");
    }

    @Test
    void refreshLogoutAndLogoutAllRevokeRefreshTokenSessions()
            throws Exception {
        String email = createVerifiedUser();
        JsonNode firstLogin = dataOf(
                login(email, PASSWORD)
                        .andExpect(status().isOk())
                        .andReturn()
        );
        String firstRefreshToken = firstLogin.path("refreshToken").asString();

        JsonNode refreshed = dataOf(
                postJson(
                        AUTH_PATH + "/refresh",
                        new RefreshRequest(firstRefreshToken)
                )
                        .andExpect(status().isOk())
                        .andReturn()
        );
        String rotatedRefreshToken =
                refreshed.path("refreshToken").asString();
        assertNotEquals("", rotatedRefreshToken.trim());
        assertNotEquals(firstRefreshToken, rotatedRefreshToken);

        postJson(
                        AUTH_PATH + "/logout",
                        new RefreshRequest(rotatedRefreshToken)
                )
                .andExpect(status().isOk());
        postJson(
                        AUTH_PATH + "/refresh",
                        new RefreshRequest(rotatedRefreshToken)
                )
                .andExpect(status().isUnauthorized());

        JsonNode secondLogin = dataOf(
                login(email, PASSWORD)
                        .andExpect(status().isOk())
                        .andReturn()
        );
        String secondRefreshToken =
                secondLogin.path("refreshToken").asString();
        mockMvc.perform(
                        post(AUTH_PATH + "/logout-all")
                                .header(
                                        "Authorization",
                                        "Bearer "
                                                + secondLogin.path("accessToken").asString()
                                )
                )
                .andExpect(status().isOk());
        postJson(
                        AUTH_PATH + "/refresh",
                        new RefreshRequest(secondRefreshToken)
                )
                .andExpect(status().isUnauthorized());

        JsonNode loginAfterRevocation = dataOf(
                login(email, PASSWORD)
                        .andExpect(status().isOk())
                        .andReturn()
        );
        assertNotEquals(
                "",
                loginAfterRevocation.path("accessToken").asString().trim()
        );
    }

    @Test
    void passwordChangeAndResetReplaceCredentialsAndRevokeSessions()
            throws Exception {
        String email = createVerifiedUser();
        JsonNode firstLogin = dataOf(
                login(email, PASSWORD)
                        .andExpect(status().isOk())
                        .andReturn()
        );
        String firstAccessToken = firstLogin.path("accessToken").asString();
        String firstRefreshToken = firstLogin.path("refreshToken").asString();

        postJson(
                        AUTH_PATH + "/change-password",
                        firstAccessToken,
                        new ChangePasswordRequest(PASSWORD, CHANGED_PASSWORD)
                )
                .andExpect(status().isOk());
        postJson(
                        AUTH_PATH + "/refresh",
                        new RefreshRequest(firstRefreshToken)
                )
                .andExpect(status().isUnauthorized());
        login(email, PASSWORD)
                .andExpect(status().isUnauthorized());

        JsonNode changedPasswordLogin = dataOf(
                login(email, CHANGED_PASSWORD)
                        .andExpect(status().isOk())
                        .andReturn()
        );
        String resetRevocationToken =
                changedPasswordLogin.path("refreshToken").asString();

        postJson(
                        AUTH_PATH + "/forgot-password",
                        new ForgotPasswordRequest(email)
                )
                .andExpect(status().isOk());

        var emailCaptor =
                org.mockito.ArgumentCaptor.forClass(EmailMessage.class);
        verify(emailProvider).send(emailCaptor.capture());
        Matcher tokenMatcher = RESET_TOKEN_PATTERN.matcher(
                emailCaptor.getValue().textContent()
        );
        assertTrue(tokenMatcher.find(), "Reset token was not included in email");
        String resetToken = tokenMatcher.group(1);

        postJson(
                        AUTH_PATH + "/reset-password",
                        new ResetPasswordRequest(resetToken, RESET_PASSWORD)
                )
                .andExpect(status().isOk());
        postJson(
                        AUTH_PATH + "/refresh",
                        new RefreshRequest(resetRevocationToken)
                )
                .andExpect(status().isUnauthorized());
        login(email, CHANGED_PASSWORD)
                .andExpect(status().isUnauthorized());

        JsonNode resetPasswordLogin = dataOf(
                login(email, RESET_PASSWORD)
                        .andExpect(status().isOk())
                        .andReturn()
        );
        assertNotEquals(
                "",
                resetPasswordLogin.path("refreshToken").asString().trim()
        );
    }

    private String createVerifiedUser() {
        String email = "auth-" + UUID.randomUUID() + "@example.test";
        User user = new User(
                email,
                passwordEncoder.encode(PASSWORD),
                Role.PATIENT
        );
        user.markEmailVerified();
        userRepository.save(user);
        return email;
    }

    private ResultActions login(String email, String password)
            throws Exception {
        return postJson(
                AUTH_PATH + "/login",
                new LoginRequest(email, password)
        );
    }

    private ResultActions postJson(String path, Object body)
            throws Exception {
        return mockMvc.perform(
                post(path)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(body))
        );
    }

    private ResultActions postJson(
            String path,
            String accessToken,
            Object body
    ) throws Exception {
        return mockMvc.perform(
                post(path)
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(body))
        );
    }

    private JsonNode dataOf(MvcResult result) throws Exception {
        return objectMapper
                .readTree(result.getResponse().getContentAsString())
                .path("data");
    }
}
