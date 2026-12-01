package com.beanstack.qure.scheduling;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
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

import com.beanstack.qure.doctor.domain.DoctorProfile;
import com.beanstack.qure.doctor.infrastructure.DoctorProfileRepository;
import com.beanstack.qure.identity.api.dto.LoginRequest;
import com.beanstack.qure.identity.domain.Role;
import com.beanstack.qure.identity.domain.User;
import com.beanstack.qure.identity.infrastructure.UserRepository;
import com.beanstack.qure.notification.provider.EmailProvider;
import com.beanstack.qure.scheduling.api.dto.ScheduleExceptionRequest;
import com.beanstack.qure.scheduling.api.dto.WeeklyScheduleRequest;
import com.beanstack.qure.scheduling.domain.ScheduleExceptionType;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"test", "workflow-persistent"})
class DoctorScheduleAvailabilityWorkflowTest {

    private static final String PASSWORD = "Workflow-Test-123!";
    private static final ZoneId CLINIC_ZONE = ZoneId.of("Asia/Kolkata");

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
    void doctorScheduleAndExceptionsDriveDirectoryAndAvailability()
            throws Exception {
        String uniqueSuffix = UUID.randomUUID().toString().substring(0, 8);
        String doctorEmail =
                "doctor-" + uniqueSuffix + "@example.test";
        String doctorToken = createAndLogin(Role.DOCTOR, doctorEmail);
        String patientToken = createAndLogin(
                Role.PATIENT,
                "patient-" + UUID.randomUUID() + "@example.test"
        );
        DoctorProfile doctor = createApprovedDoctor(
                doctorEmail,
                "Dr. Workflow " + uniqueSuffix
        );

        LocalDate availableDate =
                LocalDate.now(CLINIC_ZONE).plusDays(14);
        DayOfWeek dayOfWeek = availableDate.getDayOfWeek();
        String schedulePath = "/api/v1/doctors/me/schedules";

        JsonNode createdSchedule = dataOf(
                performJson(
                        HttpMethod.POST,
                        schedulePath,
                        doctorToken,
                        scheduleRequest(dayOfWeek, LocalTime.of(9, 0), LocalTime.of(11, 0))
                )
                        .andExpect(status().isCreated())
                        .andReturn()
        );
        String scheduleId = createdSchedule.path("id").asString();
        assertFalse(scheduleId.isBlank());
        assertEquals(dayOfWeek.name(), createdSchedule.path("dayOfWeek").asString());
        assertTrue(createdSchedule.path("active").asBoolean());

        JsonNode schedules = dataOf(
                getJson(schedulePath, doctorToken)
                        .andExpect(status().isOk())
                        .andReturn()
        );
        assertEquals(1, schedules.size());

        JsonNode updatedSchedule = dataOf(
                performJson(
                        HttpMethod.PUT,
                        schedulePath + "/" + scheduleId,
                        doctorToken,
                        scheduleRequest(dayOfWeek, LocalTime.of(9, 30), LocalTime.of(11, 30))
                )
                        .andExpect(status().isOk())
                        .andReturn()
        );
        assertEquals("09:30:00", updatedSchedule.path("startTime").asString());

        JsonNode directory = dataOf(
                mockMvc.perform(
                                get("/api/v1/doctors")
                                        .param("search", uniqueSuffix)
                                        .header(
                                                "Authorization",
                                                "Bearer " + patientToken
                                        )
                        )
                        .andExpect(status().isOk())
                        .andReturn()
        );
        JsonNode doctors = directory.path("doctors");
        assertEquals(1, doctors.size());
        assertEquals(
                doctor.getId().toString(),
                doctors.get(0).path("id").asString()
        );
        assertEquals(
                "Dr. Workflow " + uniqueSuffix,
                doctors.get(0).path("displayName").asString()
        );

        String availabilityPath =
                "/api/v1/doctors/" + doctor.getId() + "/availability";
        JsonNode availableSlots = dataOf(
                mockMvc.perform(
                                get(availabilityPath)
                                        .param("date", availableDate.toString())
                                        .header(
                                                "Authorization",
                                                "Bearer " + patientToken
                                        )
                        )
                        .andExpect(status().isOk())
                        .andReturn()
        );
        assertTrue(availableSlots.size() > 0);
        assertEquals(
                30,
                availableSlots.get(0).path("durationMinutes").asInt()
        );

        JsonNode availabilityRange = dataOf(
                mockMvc.perform(
                                get(availabilityPath + "/range")
                                        .param("startDate", availableDate.toString())
                                        .param("endDate", availableDate.toString())
                                        .header(
                                                "Authorization",
                                                "Bearer " + patientToken
                                        )
                        )
                        .andExpect(status().isOk())
                        .andReturn()
        );
        assertEquals(1, availabilityRange.size());
        assertTrue(availabilityRange.get(0).path("available").asBoolean());
        assertTrue(availabilityRange.get(0).path("totalSlots").asInt() > 0);

        String exceptionsPath =
                "/api/v1/doctors/me/schedule-exceptions";
        ScheduleExceptionRequest leaveRequest = new ScheduleExceptionRequest(
                availableDate,
                ScheduleExceptionType.FULL_DAY_LEAVE,
                "Workflow clinic closure",
                List.of()
        );
        JsonNode createdException = dataOf(
                performJson(
                        HttpMethod.POST,
                        exceptionsPath,
                        doctorToken,
                        leaveRequest
                )
                        .andExpect(status().isCreated())
                        .andReturn()
        );
        String exceptionId = createdException.path("id").asString();
        assertEquals("FULL_DAY_LEAVE", createdException.path("exceptionType").asString());
        assertTrue(createdException.path("active").asBoolean());

        JsonNode activeExceptions = dataOf(
                getJson(exceptionsPath, doctorToken)
                        .andExpect(status().isOk())
                        .andReturn()
        );
        assertEquals(1, activeExceptions.size());

        JsonNode exceptionsInRange = dataOf(
                mockMvc.perform(
                                get(exceptionsPath + "/range")
                                        .param("startDate", availableDate.toString())
                                        .param("endDate", availableDate.toString())
                                        .header(
                                                "Authorization",
                                                "Bearer " + doctorToken
                                        )
                        )
                        .andExpect(status().isOk())
                        .andReturn()
        );
        assertEquals(1, exceptionsInRange.size());

        JsonNode slotsDuringLeave = dataOf(
                mockMvc.perform(
                                get(availabilityPath)
                                        .param("date", availableDate.toString())
                                        .header(
                                                "Authorization",
                                                "Bearer " + patientToken
                                        )
                        )
                        .andExpect(status().isOk())
                        .andReturn()
        );
        assertTrue(slotsDuringLeave.isEmpty());

        JsonNode updatedException = dataOf(
                performJson(
                        HttpMethod.PUT,
                        exceptionsPath + "/" + exceptionId,
                        doctorToken,
                        new ScheduleExceptionRequest(
                                availableDate,
                                ScheduleExceptionType.FULL_DAY_LEAVE,
                                "Updated workflow clinic closure",
                                List.of()
                        )
                )
                        .andExpect(status().isOk())
                        .andReturn()
        );
        assertEquals(
                "Updated workflow clinic closure",
                updatedException.path("reason").asString()
        );

        performJson(
                HttpMethod.DELETE,
                exceptionsPath + "/" + exceptionId,
                doctorToken,
                null
        ).andExpect(status().isOk());

        JsonNode restoredSlots = dataOf(
                mockMvc.perform(
                                get(availabilityPath)
                                        .param("date", availableDate.toString())
                                        .header(
                                                "Authorization",
                                                "Bearer " + patientToken
                                        )
                        )
                        .andExpect(status().isOk())
                        .andReturn()
        );
        assertTrue(restoredSlots.size() > 0);

        performJson(
                HttpMethod.DELETE,
                schedulePath + "/" + scheduleId,
                doctorToken,
                null
        ).andExpect(status().isOk());

        JsonNode remainingSchedules = dataOf(
                getJson(schedulePath, doctorToken)
                        .andExpect(status().isOk())
                        .andReturn()
        );
        assertEquals(1, remainingSchedules.size());
        assertFalse(remainingSchedules.get(0).path("active").asBoolean());
    }

    private String createAndLogin(Role role, String email) throws Exception {
        User user = new User(
                email,
                passwordEncoder.encode(PASSWORD),
                role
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
        return accessToken;
    }

    private DoctorProfile createApprovedDoctor(
            String email,
            String displayName
    ) {
        User doctorUser = userRepository
                .findByEmailIgnoreCase(email)
                .orElseThrow();
        DoctorProfile profile = new DoctorProfile(
                doctorUser.getId(),
                displayName,
                "Family Medicine",
                "MBBS, MD",
                12,
                null,
                "Primary Care",
                new BigDecimal("75.00"),
                null
        );
        profile.approve();
        return doctorProfileRepository.save(profile);
    }

    private WeeklyScheduleRequest scheduleRequest(
            DayOfWeek dayOfWeek,
            LocalTime startTime,
            LocalTime endTime
    ) {
        return new WeeklyScheduleRequest(
                dayOfWeek,
                startTime,
                endTime,
                30,
                0,
                List.of()
        );
    }

    private ResultActions getJson(String path, String accessToken)
            throws Exception {
        return mockMvc.perform(
                get(path)
                        .header("Authorization", "Bearer " + accessToken)
        );
    }

    private ResultActions performJson(
            HttpMethod method,
            String path,
            String accessToken,
            Object body
    ) throws Exception {
        var requestBuilder = request(method, path)
                .header("Authorization", "Bearer " + accessToken);
        if (body != null) {
            requestBuilder
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsBytes(body));
        }
        return mockMvc.perform(requestBuilder);
    }

    private JsonNode dataOf(MvcResult result) throws Exception {
        return objectMapper
                .readTree(result.getResponse().getContentAsString())
                .path("data");
    }
}
