package com.beanstack.qure.identity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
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
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import com.beanstack.qure.doctor.api.dto.DoctorProfileRequest;
import com.beanstack.qure.doctor.api.dto.DoctorProfileStatusRequest;
import com.beanstack.qure.doctor.domain.DoctorProfile;
import com.beanstack.qure.doctor.domain.DoctorProfileStatus;
import com.beanstack.qure.doctor.infrastructure.DoctorProfileRepository;
import com.beanstack.qure.identity.api.dto.DoctorAccountRequest;
import com.beanstack.qure.identity.api.dto.LoginRequest;
import com.beanstack.qure.identity.api.dto.VerifyEmailRequest;
import com.beanstack.qure.identity.domain.Role;
import com.beanstack.qure.identity.domain.User;
import com.beanstack.qure.identity.infrastructure.UserRepository;
import com.beanstack.qure.notification.provider.EmailMessage;
import com.beanstack.qure.notification.provider.EmailProvider;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"test", "workflow-persistent"})
class AdminDoctorProvisioningWorkflowTest {

    private static final String ADMIN_PASSWORD = "Workflow-Admin-123!";
    private static final String PATIENT_PASSWORD = "Workflow-Patient-123!";
    private static final Pattern VERIFICATION_TOKEN_PATTERN =
            Pattern.compile("[?&]token=([A-Za-z0-9_-]+)");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DoctorProfileRepository doctorProfileRepository;

    @MockitoBean
    private EmailProvider emailProvider;

    @Test
    void adminCanProvisionVerifyAndApproveDoctorProfile() throws Exception {
        when(emailProvider.send(any(EmailMessage.class)))
                .thenReturn("workflow-email-id");
        String adminToken = createAndLogin(
                Role.ADMIN,
                "admin-" + UUID.randomUUID() + "@example.test",
                ADMIN_PASSWORD
        );
        String doctorEmail =
                "doctor-" + UUID.randomUUID() + "@example.test";

        JsonNode account = dataOf(
                performJson(
                        HttpMethod.POST,
                        "/api/v1/admin/users/doctors",
                        adminToken,
                        new DoctorAccountRequest(doctorEmail)
                )
                        .andExpect(status().isCreated())
                        .andReturn()
        );
        UUID doctorUserId = UUID.fromString(account.path("userId").asString());
        String temporaryPassword =
                account.path("temporaryPassword").asString();
        assertEquals("DOCTOR", account.path("role").asString());
        assertTrue(account.path("mustChangePassword").asBoolean());
        assertFalse(temporaryPassword.isBlank());

        User provisionedDoctor = userRepository.findById(doctorUserId)
                .orElseThrow();
        assertEquals(doctorEmail, provisionedDoctor.getEmail());
        assertFalse(provisionedDoctor.isEmailVerified());
        assertTrue(provisionedDoctor.mustChangePassword());
        assertTrue(passwordEncoder.matches(
                temporaryPassword,
                provisionedDoctor.getPasswordHash()
        ));

        ArgumentCaptor<EmailMessage> emailCaptor =
                ArgumentCaptor.forClass(EmailMessage.class);
        verify(emailProvider).send(emailCaptor.capture());
        Matcher tokenMatcher = VERIFICATION_TOKEN_PATTERN.matcher(
                emailCaptor.getValue().textContent()
        );
        assertTrue(tokenMatcher.find(), "Verification token was not included");
        performJson(
                HttpMethod.POST,
                "/api/v1/auth/verify-email",
                null,
                new VerifyEmailRequest(tokenMatcher.group(1))
        ).andExpect(status().isOk());

        User verifiedDoctor = userRepository.findById(doctorUserId)
                .orElseThrow();
        assertTrue(verifiedDoctor.isEmailVerified());

        String profilePath =
                "/api/v1/admin/doctors/" + doctorUserId + "/profile";
        JsonNode createdProfile = dataOf(
                performJson(
                        HttpMethod.POST,
                        profilePath,
                        adminToken,
                        profileRequest("Dr. Workflow One", new BigDecimal("125.00"))
                )
                        .andExpect(status().isCreated())
                        .andReturn()
        );
        assertEquals("Dr. Workflow One", createdProfile.path("displayName").asString());
        assertEquals("PENDING", createdProfile.path("profileStatus").asString());
        assertTrue(doctorProfileRepository.findByUserId(doctorUserId).isPresent());

        JsonNode updatedProfile = dataOf(
                performJson(
                        HttpMethod.PUT,
                        profilePath,
                        adminToken,
                        profileRequest("Dr. Workflow Updated", new BigDecimal("150.00"))
                )
                        .andExpect(status().isOk())
                        .andReturn()
        );
        assertEquals(
                "Dr. Workflow Updated",
                updatedProfile.path("displayName").asString()
        );
        assertEquals(
                0,
                new BigDecimal("150.00").compareTo(
                        new BigDecimal(
                                updatedProfile.path("consultationFee").asString()
                        )
                )
        );
        assertEquals("PENDING", updatedProfile.path("profileStatus").asString());

        JsonNode approvedProfile = dataOf(
                performJson(
                        HttpMethod.PATCH,
                        profilePath + "/status",
                        adminToken,
                        new DoctorProfileStatusRequest(DoctorProfileStatus.APPROVED)
                )
                        .andExpect(status().isOk())
                        .andReturn()
        );
        assertEquals("APPROVED", approvedProfile.path("profileStatus").asString());

        DoctorProfile persistedProfile = doctorProfileRepository
                .findByUserId(doctorUserId)
                .orElseThrow();
        assertEquals(
                DoctorProfileStatus.APPROVED,
                persistedProfile.getProfileStatus()
        );
    }

    @Test
    void nonAdminCannotProvisionDoctorAccount() throws Exception {
        String patientToken = createAndLogin(
                Role.PATIENT,
                "patient-" + UUID.randomUUID() + "@example.test",
                PATIENT_PASSWORD
        );

        performJson(
                HttpMethod.POST,
                "/api/v1/admin/users/doctors",
                patientToken,
                new DoctorAccountRequest(
                        "unauthorized-" + UUID.randomUUID() + "@example.test"
                )
        ).andExpect(status().isForbidden());
    }

    private String createAndLogin(
            Role role,
            String email,
            String password
    ) throws Exception {
        User user = new User(
                email,
                passwordEncoder.encode(password),
                role
        );
        user.markEmailVerified();
        userRepository.save(user);

        MvcResult result = mockMvc.perform(
                        request(HttpMethod.POST, "/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsBytes(
                                        new LoginRequest(email, password)
                                ))
                )
                .andExpect(status().isOk())
                .andReturn();

        String accessToken = objectMapper
                .readTree(result.getResponse().getContentAsString())
                .path("data")
                .path("accessToken")
                .asString();
        assertFalse(accessToken.isBlank());
        return accessToken;
    }

    private DoctorProfileRequest profileRequest(
            String displayName,
            BigDecimal consultationFee
    ) {
        return new DoctorProfileRequest(
                displayName,
                "Family Medicine",
                "MBBS, MD",
                12,
                "Seed-independent workflow doctor profile",
                "Primary Care",
                consultationFee,
                "100 Workflow Clinic Road"
        );
    }

    private ResultActions performJson(
            HttpMethod method,
            String path,
            String accessToken,
            Object body
    ) throws Exception {
        var requestBuilder = request(method, path)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsBytes(body));

        if (accessToken != null) {
            requestBuilder.header("Authorization", "Bearer " + accessToken);
        }

        return mockMvc.perform(requestBuilder);
    }

    private JsonNode dataOf(MvcResult result) throws Exception {
        return objectMapper
                .readTree(result.getResponse().getContentAsString())
                .path("data");
    }
}
