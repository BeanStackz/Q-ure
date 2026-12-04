package com.beanstack.qure.identity;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.beanstack.qure.doctor.api.dto.DoctorProfileRequest;
import com.beanstack.qure.doctor.domain.DoctorProfile;
import com.beanstack.qure.doctor.domain.DoctorProfileStatus;
import com.beanstack.qure.doctor.infrastructure.DoctorProfileRepository;
import com.beanstack.qure.identity.api.dto.DoctorRegistrationRequest;
import com.beanstack.qure.identity.api.dto.VerifyEmailRequest;
import com.beanstack.qure.identity.domain.User;
import com.beanstack.qure.identity.infrastructure.UserRepository;
import com.beanstack.qure.notification.provider.EmailMessage;
import com.beanstack.qure.notification.provider.EmailProvider;

import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"test", "workflow-persistent"})
class DoctorSelfRegistrationWorkflowTest {

    private static final Pattern VERIFICATION_TOKEN_PATTERN =
            Pattern.compile("[?&]token=([A-Za-z0-9_-]+)");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DoctorProfileRepository doctorProfileRepository;

    @MockitoBean
    private EmailProvider emailProvider;

    @Test
    void verifiesDoctorAndAutomaticallyApprovesProfile() throws Exception {
        String email = "doctor-" + UUID.randomUUID() + "@example.test";
        when(emailProvider.send(any(EmailMessage.class)))
                .thenReturn("workflow-email-id");

        DoctorRegistrationRequest request = new DoctorRegistrationRequest(
                email,
                "Workflow-Doctor-123!",
                new DoctorProfileRequest(
                        "Dr. Workflow",
                        "Family Medicine",
                        "MBBS",
                        8,
                        "Workflow doctor profile",
                        "Primary Care",
                        new BigDecimal("125.00"),
                        "100 Workflow Clinic Road"
                )
        );

        mockMvc.perform(post("/api/v1/auth/register/doctor")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(request)))
                .andExpect(status().isCreated());

        User unverifiedDoctor = userRepository
                .findByEmailIgnoreCase(email)
                .orElseThrow();
        DoctorProfile pendingProfile = doctorProfileRepository
                .findByUserId(unverifiedDoctor.getId())
                .orElseThrow();

        assertFalse(unverifiedDoctor.isEmailVerified());
        assertEquals(
                DoctorProfileStatus.PENDING,
                pendingProfile.getProfileStatus()
        );

        ArgumentCaptor<EmailMessage> emailCaptor =
                ArgumentCaptor.forClass(EmailMessage.class);
        verify(emailProvider).send(emailCaptor.capture());
        Matcher tokenMatcher = VERIFICATION_TOKEN_PATTERN.matcher(
                emailCaptor.getValue().textContent()
        );
        assertTrue(tokenMatcher.find(), "Verification token was not included");

        mockMvc.perform(post("/api/v1/auth/verify-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(
                                new VerifyEmailRequest(tokenMatcher.group(1))
                        )))
                .andExpect(status().isOk());

        User verifiedDoctor = userRepository
                .findByEmailIgnoreCase(email)
                .orElseThrow();
        DoctorProfile approvedProfile = doctorProfileRepository
                .findByUserId(verifiedDoctor.getId())
                .orElseThrow();

        assertTrue(verifiedDoctor.isEmailVerified());
        assertEquals(
                DoctorProfileStatus.APPROVED,
                approvedProfile.getProfileStatus()
        );
    }
}
