package com.beanstack.qure.identity;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.beanstack.qure.identity.api.dto.RegisterRequest;
import com.beanstack.qure.identity.api.dto.VerifyEmailRequest;
import com.beanstack.qure.identity.domain.User;
import com.beanstack.qure.identity.infrastructure.UserRepository;
import com.beanstack.qure.notification.provider.EmailMessage;
import com.beanstack.qure.notification.provider.EmailProvider;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers
class PatientRegistrationVerificationWorkflowTest {

    private static final Pattern VERIFICATION_TOKEN_PATTERN =
            Pattern.compile("[?&]token=([A-Za-z0-9_-]+)");

    @Container
    private static final PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @MockitoBean
    private EmailProvider emailProvider;

    @Test
    @WithAnonymousUser
    void registersAndVerifiesPatientWithoutCallingBrevo() throws Exception {
        String email = "workflow-" + UUID.randomUUID() + "@example.test";
        String password = "Workflow-Test-123!";

        when(emailProvider.send(any(EmailMessage.class)))
                .thenReturn("test-email-id");

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(
                                new RegisterRequest(email, password)
                        )))
                .andExpect(status().isCreated());

        User unverifiedUser = userRepository
                .findByEmailIgnoreCase(email)
                .orElseThrow();
        assertFalse(unverifiedUser.isEmailVerified());

        ArgumentCaptor<EmailMessage> emailCaptor =
                ArgumentCaptor.forClass(EmailMessage.class);
        verify(emailProvider).send(emailCaptor.capture());

        Matcher tokenMatcher = VERIFICATION_TOKEN_PATTERN.matcher(
                emailCaptor.getValue().textContent()
        );
        assertTrue(tokenMatcher.find(), "Verification token was not included");
        String token = tokenMatcher.group(1);

        mockMvc.perform(post("/api/v1/auth/verify-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(
                                new VerifyEmailRequest(token)
                        )))
                .andExpect(status().isOk());

        User verifiedUser = userRepository
                .findByEmailIgnoreCase(email)
                .orElseThrow();
        assertTrue(verifiedUser.isEmailVerified());
    }
}
