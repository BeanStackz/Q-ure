package com.beanstack.qure.identity;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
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

import tools.jackson.databind.ObjectMapper;

import com.beanstack.qure.identity.api.dto.DoctorAccountRequest;
import com.beanstack.qure.identity.api.dto.LoginRequest;
import com.beanstack.qure.identity.domain.Role;
import com.beanstack.qure.identity.domain.User;
import com.beanstack.qure.identity.infrastructure.UserRepository;
import com.beanstack.qure.notification.provider.EmailProvider;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"test", "workflow-persistent"})
class AdminDoctorProvisioningWorkflowTest {

    private static final String PATIENT_PASSWORD = "Workflow-Patient-123!";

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
}
