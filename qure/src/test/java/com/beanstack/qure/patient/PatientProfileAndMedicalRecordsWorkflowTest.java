package com.beanstack.qure.patient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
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

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import com.beanstack.qure.identity.api.dto.LoginRequest;
import com.beanstack.qure.identity.domain.Role;
import com.beanstack.qure.identity.domain.User;
import com.beanstack.qure.identity.infrastructure.UserRepository;
import com.beanstack.qure.notification.provider.EmailProvider;
import com.beanstack.qure.patient.api.dto.AllergyRequest;
import com.beanstack.qure.patient.api.dto.ConditionRequest;
import com.beanstack.qure.patient.api.dto.MedicalProfileRequest;
import com.beanstack.qure.patient.api.dto.MedicationRequest;
import com.beanstack.qure.patient.api.dto.PatientProfileRequest;
import com.beanstack.qure.patient.domain.AllergySeverity;
import com.beanstack.qure.patient.domain.BloodGroup;
import com.beanstack.qure.patient.domain.ConditionStatus;
import com.beanstack.qure.patient.domain.Gender;
import com.beanstack.qure.patient.domain.MedicationStatus;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"test", "workflow-persistent"})
class PatientProfileAndMedicalRecordsWorkflowTest {

    private static final String PASSWORD = "Workflow-Test-123!";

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
    void patientCanCreateAndRetrieveProfileAndMedicalProfile() throws Exception {
        PatientAccount patient = createPatient();
        PatientProfileRequest profileRequest = new PatientProfileRequest(
                "Asha",
                "Workflow",
                LocalDate.of(1994, 3, 7),
                Gender.FEMALE,
                "+14155550123",
                "123 Test Street",
                "Springfield",
                "California",
                "90210"
        );

        JsonNode savedProfile = dataOf(
                putJson("/api/v1/patients/me", patient.accessToken(), profileRequest)
                        .andExpect(status().isOk())
                        .andReturn()
        );
        assertEquals("Asha", savedProfile.path("firstName").asString());
        assertEquals("Workflow", savedProfile.path("lastName").asString());

        JsonNode retrievedProfile = dataOf(
                getJson("/api/v1/patients/me", patient.accessToken())
                        .andExpect(status().isOk())
                        .andReturn()
        );
        assertEquals(savedProfile.path("id").asString(), retrievedProfile.path("id").asString());
        assertEquals("90210", retrievedProfile.path("postalCode").asString());

        MedicalProfileRequest medicalProfileRequest = new MedicalProfileRequest(
                BloodGroup.O_POSITIVE,
                "Sam Workflow",
                "+14155550124",
                "Sibling"
        );
        JsonNode savedMedicalProfile = dataOf(
                putJson(
                        "/api/v1/patients/me/medical-profile",
                        patient.accessToken(),
                        medicalProfileRequest
                )
                        .andExpect(status().isOk())
                        .andReturn()
        );
        assertEquals(
                "O_POSITIVE",
                savedMedicalProfile.path("bloodGroup").asString()
        );

        JsonNode retrievedMedicalProfile = dataOf(
                getJson(
                        "/api/v1/patients/me/medical-profile",
                        patient.accessToken()
                )
                        .andExpect(status().isOk())
                        .andReturn()
        );
        assertEquals(
                savedMedicalProfile.path("id").asString(),
                retrievedMedicalProfile.path("id").asString()
        );
        assertEquals(
                "Sam Workflow",
                retrievedMedicalProfile.path("emergencyContactName").asString()
        );

        JsonNode summary = dataOf(
                getJson("/api/v1/patients/me/summary", patient.accessToken())
                        .andExpect(status().isOk())
                        .andReturn()
        );
        assertEquals("Asha", summary.path("patientProfile").path("firstName").asString());
        assertEquals(
                "O_POSITIVE",
                summary.path("medicalProfile").path("bloodGroup").asString()
        );
        assertTrue(summary.path("allergies").isArray());
        assertTrue(summary.path("conditions").isArray());
        assertTrue(summary.path("medications").isArray());
    }

    @Test
    void patientCanManageAndArchiveMedicalHistoryRecords() throws Exception {
        PatientAccount patient = createPatient();
        savePatientProfile(patient.accessToken());

        JsonNode createdAllergy = dataOf(
                postJson(
                        "/api/v1/patients/me/medical-history/allergies",
                        patient.accessToken(),
                        new AllergyRequest(
                                "Peanuts",
                                "Hives",
                                AllergySeverity.MODERATE,
                                "Initial allergy record"
                        )
                )
                        .andExpect(status().isCreated())
                        .andReturn()
        );
        String allergyId = createdAllergy.path("id").asString();
        assertFalse(allergyId.isBlank());

        JsonNode updatedAllergy = dataOf(putJson(
                        "/api/v1/patients/me/medical-history/allergies/" + allergyId,
                        patient.accessToken(),
                        new AllergyRequest(
                                "Peanuts",
                                "Breathing difficulty",
                                AllergySeverity.SEVERE,
                                "Updated allergy record"
                        )
                )
                        .andExpect(status().isOk())
                        .andReturn());
        assertEquals("SEVERE", updatedAllergy.path("severity").asString());

        JsonNode allergies = dataOf(
                getJson(
                        "/api/v1/patients/me/medical-history/allergies",
                        patient.accessToken()
                )
                        .andExpect(status().isOk())
                        .andReturn()
        );
        assertEquals(1, allergies.size());
        assertEquals("SEVERE", allergies.get(0).path("severity").asString());

        deleteJson(
                "/api/v1/patients/me/medical-history/allergies/" + allergyId,
                patient.accessToken()
        ).andExpect(status().isOk());

        JsonNode createdCondition = dataOf(
                postJson(
                        "/api/v1/patients/me/medical-history/conditions",
                        patient.accessToken(),
                        new ConditionRequest(
                                "Asthma",
                                LocalDate.of(2020, 5, 1),
                                ConditionStatus.ACTIVE,
                                "Initial condition record"
                        )
                )
                        .andExpect(status().isCreated())
                        .andReturn()
        );
        String conditionId = createdCondition.path("id").asString();
        assertFalse(conditionId.isBlank());

        dataOf(putJson(
                        "/api/v1/patients/me/medical-history/conditions/" + conditionId,
                        patient.accessToken(),
                        new ConditionRequest(
                                "Asthma",
                                LocalDate.of(2020, 5, 1),
                                ConditionStatus.CHRONIC,
                                "Updated condition record"
                        )
                )
                        .andExpect(status().isOk())
                        .andReturn());
        JsonNode conditions = dataOf(
                getJson(
                        "/api/v1/patients/me/medical-history/conditions",
                        patient.accessToken()
                )
                        .andExpect(status().isOk())
                        .andReturn()
        );
        assertEquals(1, conditions.size());
        assertEquals("CHRONIC", conditions.get(0).path("status").asString());

        deleteJson(
                "/api/v1/patients/me/medical-history/conditions/" + conditionId,
                patient.accessToken()
        ).andExpect(status().isOk());

        JsonNode createdMedication = dataOf(
                postJson(
                        "/api/v1/patients/me/medical-history/medications",
                        patient.accessToken(),
                        new MedicationRequest(
                                "Workflow inhaler",
                                "100 mcg",
                                "Twice daily",
                                "Inhalation",
                                LocalDate.now().minusDays(30),
                                null,
                                MedicationStatus.ACTIVE,
                                "Initial medication record"
                        )
                )
                        .andExpect(status().isCreated())
                        .andReturn()
        );
        String medicationId = createdMedication.path("id").asString();
        assertFalse(medicationId.isBlank());

        dataOf(putJson(
                        "/api/v1/patients/me/medical-history/medications/" + medicationId,
                        patient.accessToken(),
                        new MedicationRequest(
                                "Workflow inhaler",
                                "100 mcg",
                                "Once daily",
                                "Inhalation",
                                LocalDate.now().minusDays(30),
                                null,
                                MedicationStatus.DISCONTINUED,
                                "Updated medication record"
                        )
                )
                        .andExpect(status().isOk())
                        .andReturn());
        JsonNode medications = dataOf(
                getJson(
                        "/api/v1/patients/me/medical-history/medications",
                        patient.accessToken()
                )
                        .andExpect(status().isOk())
                        .andReturn()
        );
        assertEquals(1, medications.size());
        assertEquals(
                "DISCONTINUED",
                medications.get(0).path("status").asString()
        );

        deleteJson(
                "/api/v1/patients/me/medical-history/medications/" + medicationId,
                patient.accessToken()
        ).andExpect(status().isOk());

        JsonNode summary = dataOf(
                getJson("/api/v1/patients/me/summary", patient.accessToken())
                        .andExpect(status().isOk())
                        .andReturn()
        );
        assertEquals(0, summary.path("allergies").size());
        assertEquals(0, summary.path("conditions").size());
        assertEquals(0, summary.path("medications").size());
    }

    private PatientAccount createPatient() throws Exception {
        String email = "patient-" + UUID.randomUUID() + "@example.test";
        User user = new User(
                email,
                passwordEncoder.encode(PASSWORD),
                Role.PATIENT
        );
        user.markEmailVerified();
        userRepository.save(user);

        MvcResult result = mockMvc.perform(
                        request(HttpMethod.POST, "/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsBytes(
                                        new LoginRequest(email, PASSWORD)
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
        return new PatientAccount(accessToken);
    }

    private void savePatientProfile(String accessToken) throws Exception {
        putJson(
                "/api/v1/patients/me",
                accessToken,
                new PatientProfileRequest(
                        "Asha",
                        "Workflow",
                        LocalDate.of(1994, 3, 7),
                        Gender.FEMALE,
                        null,
                        null,
                        null,
                        null,
                        null
                )
        ).andExpect(status().isOk());
    }

    private ResultActions getJson(String path, String accessToken) throws Exception {
        return mockMvc.perform(
                request(HttpMethod.GET, path)
                        .header("Authorization", "Bearer " + accessToken)
        );
    }

    private ResultActions postJson(
            String path,
            String accessToken,
            Object body
    ) throws Exception {
        return jsonRequest(HttpMethod.POST, path, accessToken, body);
    }

    private ResultActions putJson(
            String path,
            String accessToken,
            Object body
    ) throws Exception {
        return jsonRequest(HttpMethod.PUT, path, accessToken, body);
    }

    private ResultActions deleteJson(
            String path,
            String accessToken
    ) throws Exception {
        return mockMvc.perform(
                request(HttpMethod.DELETE, path)
                        .header("Authorization", "Bearer " + accessToken)
        );
    }

    private ResultActions jsonRequest(
            HttpMethod method,
            String path,
            String accessToken,
            Object body
    ) throws Exception {
        return mockMvc.perform(
                request(method, path)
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

    private record PatientAccount(String accessToken) {
    }
}
