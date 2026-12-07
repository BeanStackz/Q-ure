package com.beanstack.qure.appointment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.UUID;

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

import com.beanstack.qure.appointment.api.dto.AppointmentBookingRequest;
import com.beanstack.qure.appointment.infrastructure.AppointmentRepository;
import com.beanstack.qure.doctor.domain.DoctorProfile;
import com.beanstack.qure.doctor.infrastructure.DoctorProfileRepository;
import com.beanstack.qure.identity.api.dto.LoginRequest;
import com.beanstack.qure.identity.domain.Role;
import com.beanstack.qure.identity.domain.User;
import com.beanstack.qure.identity.infrastructure.UserRepository;
import com.beanstack.qure.notification.provider.EmailProvider;
import com.beanstack.qure.notification.domain.NotificationOutbox;
import com.beanstack.qure.notification.domain.NotificationStatus;
import com.beanstack.qure.notification.infrastructure.NotificationOutboxRepository;
import com.beanstack.qure.patient.domain.PatientProfile;
import com.beanstack.qure.patient.infrastructure.PatientProfileRepository;
import com.beanstack.qure.scheduling.domain.DoctorWeeklySchedule;
import com.beanstack.qure.scheduling.infrastructure.DoctorWeeklyScheduleRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"test", "workflow-persistent"})
class AppointmentBookingWorkflowTest {

    private static final ZoneId CLINIC_ZONE =
            ZoneId.of("Asia/Kolkata");
    private static final String PASSWORD = "Workflow-Test-123!";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PatientProfileRepository patientProfileRepository;

    @Autowired
    private DoctorProfileRepository doctorProfileRepository;

    @Autowired
    private DoctorWeeklyScheduleRepository weeklyScheduleRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private NotificationOutboxRepository notificationOutboxRepository;

    @MockitoBean
    private EmailProvider emailProvider;

    @Test
    void booksAnAvailableDoctorSlot() throws Exception {
        PatientAccount patient = createPatient();
        LocalDate date = LocalDate.now(CLINIC_ZONE).plusDays(14);
        DoctorProfile doctor = createAvailableDoctor(date);
        OffsetDateTime slot = firstAvailableSlot(
                patient.accessToken(),
                doctor.getId(),
                date
        );

        MvcResult bookingResult = book(
                patient.accessToken(),
                doctor.getId(),
                slot
        )
                .andExpect(status().isOk())
                .andReturn();
        JsonNode response = objectMapper
                .readTree(bookingResult.getResponse().getContentAsString())
                .path("data");

        UUID appointmentId = UUID.fromString(response.path("id").asText());
        assertEquals(
                patient.profileId().toString(),
                response.path("patientProfileId").asText()
        );
        assertEquals(
                doctor.getId().toString(),
                response.path("doctorProfileId").asText()
        );
        assertEquals(
                slot.toInstant(),
                OffsetDateTime.parse(response.path("startAt").asText()).toInstant()
        );
        assertTrue(appointmentRepository.findById(appointmentId).isPresent());

        NotificationOutbox notification = notificationOutboxRepository
                .findByIdempotencyKey("appointment:booked:" + appointmentId)
                .orElseThrow();
        assertEquals("APPOINTMENT_BOOKED", notification.getEventType());
        assertEquals(
                "APPOINTMENT_BOOKING_CONFIRMATION",
                notification.getTemplateKey()
        );
        assertEquals(NotificationStatus.PENDING, notification.getStatus());
        assertEquals(patient.email(), notification.getRecipientAddress());
        assertEquals(
                "Workflow Patient",
                notification.getPayload().get("patientName")
        );
    }

    @Test
    void rejectsBookingASlotThatWasAlreadyTaken() throws Exception {
        PatientAccount firstPatient = createPatient();
        PatientAccount secondPatient = createPatient();
        LocalDate date = LocalDate.now(CLINIC_ZONE).plusDays(14);
        DoctorProfile doctor = createAvailableDoctor(date);
        OffsetDateTime slot = firstAvailableSlot(
                firstPatient.accessToken(),
                doctor.getId(),
                date
        );

        book(firstPatient.accessToken(), doctor.getId(), slot)
                .andExpect(status().isOk());

        book(secondPatient.accessToken(), doctor.getId(), slot)
                .andExpect(status().isConflict());

        assertEquals(
                1,
                appointmentRepository
                        .findAllByDoctorProfileIdOrderByStartAtAsc(doctor.getId())
                        .size()
        );
        assertEquals(
                1,
                notificationOutboxRepository.countByRecipientUserId(
                        firstPatient.userId()
                )
        );
        assertEquals(
                0,
                notificationOutboxRepository.countByRecipientUserId(
                        secondPatient.userId()
                )
        );
    }

    private PatientAccount createPatient() throws Exception {
        String email = "patient-" + UUID.randomUUID() + "@example.test";
        User user = new User(
                email,
                passwordEncoder.encode(PASSWORD),
                Role.PATIENT
        );
        user.markEmailVerified();
        User savedUser = userRepository.save(user);

        PatientProfile profile = new PatientProfile(savedUser.getId());
        profile.updateProfile(
                "Workflow",
                "Patient",
                LocalDate.of(1990, 1, 1),
                null,
                null,
                null,
                null,
                null,
                null
        );
        PatientProfile savedProfile =
                patientProfileRepository.save(profile);

        String accessToken = login(email);
        return new PatientAccount(
                savedProfile.getId(),
                accessToken,
                savedUser.getId(),
                email
        );
    }

    private DoctorProfile createAvailableDoctor(LocalDate date) {
        String email = "doctor-" + UUID.randomUUID() + "@example.test";
        User doctorUser = new User(
                email,
                passwordEncoder.encode(PASSWORD),
                Role.DOCTOR
        );
        doctorUser.markEmailVerified();
        User savedDoctorUser = userRepository.save(doctorUser);

        DoctorProfile doctorProfile = new DoctorProfile(
                savedDoctorUser.getId(),
                "Workflow Doctor",
                "General Practice",
                "MBBS",
                10,
                null,
                null,
                new BigDecimal("50.00"),
                null
        );
        doctorProfile.approve();
        DoctorProfile savedDoctor =
                doctorProfileRepository.save(doctorProfile);

        DayOfWeek day = date.getDayOfWeek();
        weeklyScheduleRepository.save(
                new DoctorWeeklySchedule(
                        savedDoctor.getId(),
                        day,
                        LocalTime.of(9, 0),
                        LocalTime.of(11, 0),
                        30,
                        0
                )
        );

        return savedDoctor;
    }

    private String login(String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(
                                new LoginRequest(email, PASSWORD)
                        )))
                .andExpect(status().isOk())
                .andReturn();

        String accessToken = objectMapper
                .readTree(result.getResponse().getContentAsString())
                .path("data")
                .path("accessToken")
                .asText();
        assertFalse(accessToken.isBlank());
        return accessToken;
    }

    private OffsetDateTime firstAvailableSlot(
            String accessToken,
            UUID doctorProfileId,
            LocalDate date
    ) throws Exception {
        MvcResult result = mockMvc.perform(
                        get(
                                "/api/v1/doctors/{doctorProfileId}/availability",
                                doctorProfileId
                        )
                                .param("date", date.toString())
                                .header(
                                        "Authorization",
                                        "Bearer " + accessToken
                                )
                )
                .andExpect(status().isOk())
                .andReturn();

        JsonNode slots = objectMapper
                .readTree(result.getResponse().getContentAsString())
                .path("data");
        assertTrue(slots.isArray());
        assertTrue(slots.size() > 0, "The doctor should have an available slot");
        return OffsetDateTime.parse(
                slots.get(0).path("startAt").asText()
        );
    }

    private ResultActions book(
            String accessToken,
            UUID doctorProfileId,
            OffsetDateTime startAt
    ) throws Exception {
        AppointmentBookingRequest request = new AppointmentBookingRequest(
                doctorProfileId,
                startAt,
                "Workflow booking test",
                null
        );

        return mockMvc.perform(post("/api/v1/patients/me/appointments")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsBytes(request)));
    }

    private record PatientAccount(
            UUID profileId,
            String accessToken,
            UUID userId,
            String email
    ) {
    }
}
