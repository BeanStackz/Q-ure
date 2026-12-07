package com.beanstack.qure.appointment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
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
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import com.beanstack.qure.appointment.api.dto.AppointmentBookingRequest;
import com.beanstack.qure.appointment.api.dto.AppointmentCancellationRequest;
import com.beanstack.qure.appointment.api.dto.AppointmentRescheduleRequest;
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
import com.beanstack.qure.notification.service.AppointmentNotificationService;
import com.beanstack.qure.patient.domain.PatientProfile;
import com.beanstack.qure.patient.infrastructure.PatientProfileRepository;
import com.beanstack.qure.scheduling.domain.DoctorWeeklySchedule;
import com.beanstack.qure.scheduling.infrastructure.DoctorWeeklyScheduleRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"test", "workflow-persistent"})
class AppointmentManagementWorkflowTest {

    private static final String PASSWORD = "Workflow-Test-123!";
    private static final ZoneId CLINIC_ZONE = ZoneId.of("Asia/Kolkata");
    private static final String APPOINTMENTS_PATH =
            "/api/v1/patients/me/appointments";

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
    private NotificationOutboxRepository notificationOutboxRepository;

    @Autowired
    private AppointmentNotificationService appointmentNotificationService;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @MockitoBean
    private EmailProvider emailProvider;

    @Test
    void patientCanRescheduleCancelAndReviewAppointmentHistory()
            throws Exception {
        PatientAccount patient = createPatient();
        LocalDate originalDate =
                LocalDate.now(CLINIC_ZONE).plusDays(14);
        LocalDate replacementDate = originalDate.plusDays(7);
        DoctorProfile doctor = createAvailableDoctor(originalDate);

        OffsetDateTime originalSlot = firstAvailableSlot(
                patient.accessToken(),
                doctor.getId(),
                originalDate
        );
        OffsetDateTime replacementSlot = firstAvailableSlot(
                patient.accessToken(),
                doctor.getId(),
                replacementDate
        );

        JsonNode bookedAppointment = dataOf(
                book(patient.accessToken(), doctor.getId(), originalSlot)
                        .andExpect(status().isOk())
                        .andReturn()
        );
        String originalAppointmentId =
                bookedAppointment.path("id").asString();
        assertEquals("SCHEDULED", bookedAppointment.path("status").asString());
        assertNotification(
                "appointment:booked:" + originalAppointmentId,
                "APPOINTMENT_BOOKED",
                "APPOINTMENT_BOOKING_CONFIRMATION"
        );
        enqueueReminders(
                originalAppointmentId,
                patient,
                doctor.getDisplayName(),
                originalSlot
        );

        JsonNode upcomingBeforeReschedule = dataOf(
                getJson(
                        APPOINTMENTS_PATH + "/upcoming",
                        patient.accessToken()
                )
                        .andExpect(status().isOk())
                        .andReturn()
        );
        assertEquals(1, upcomingBeforeReschedule.path("content").size());

        JsonNode rescheduledAppointment = objectMapper.readTree(
                postJson(
                        APPOINTMENTS_PATH + "/" + originalAppointmentId + "/reschedule",
                        patient.accessToken(),
                        new AppointmentRescheduleRequest(replacementSlot)
                )
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString()
        );
        String replacementAppointmentId =
                rescheduledAppointment.path("id").asString();
        assertNotEquals(originalAppointmentId, replacementAppointmentId);
        assertEquals("SCHEDULED", rescheduledAppointment.path("status").asString());
        assertNotification(
                "appointment:rescheduled:" + replacementAppointmentId,
                "APPOINTMENT_RESCHEDULED",
                "APPOINTMENT_RESCHEDULED"
        );
        assertTrue(notificationOutboxRepository
                .findByIdempotencyKey(
                        "appointment:booked:" + replacementAppointmentId
                )
                .isEmpty());
        assertEquals(
                replacementSlot.toInstant(),
                OffsetDateTime.parse(
                        rescheduledAppointment.path("startAt").asString()
                ).toInstant()
        );
        enqueueReminders(
                replacementAppointmentId,
                patient,
                doctor.getDisplayName(),
                replacementSlot
        );

        JsonNode originalAppointment = dataOf(
                getJson(
                        APPOINTMENTS_PATH + "/" + originalAppointmentId,
                        patient.accessToken()
                )
                        .andExpect(status().isOk())
                        .andReturn()
        );
        assertEquals("CANCELLED", originalAppointment.path("status").asString());
        assertCancelledReminders(originalAppointmentId);

        JsonNode upcomingAfterReschedule = dataOf(
                getJson(
                        APPOINTMENTS_PATH + "/upcoming",
                        patient.accessToken()
                )
                        .andExpect(status().isOk())
                        .andReturn()
        );
        assertEquals(1, upcomingAfterReschedule.path("content").size());
        assertEquals(
                replacementAppointmentId,
                upcomingAfterReschedule.path("content").get(0).path("id").asString()
        );

        JsonNode originalAudit = appointmentAudit(
                patient.accessToken(),
                originalAppointmentId
        );
        assertTrue(hasEvent(originalAudit.path("content"), "BOOKED"));
        assertTrue(hasEvent(originalAudit.path("content"), "RESCHEDULED"));
        assertEquals(
                replacementAppointmentId,
                findEvent(originalAudit.path("content"), "RESCHEDULED")
                        .path("relatedAppointmentId")
                        .asString()
        );

        JsonNode cancellation = objectMapper.readTree(
                postJson(
                        APPOINTMENTS_PATH + "/" + replacementAppointmentId + "/cancel",
                        patient.accessToken(),
                        new AppointmentCancellationRequest(
                                "Workflow cancellation after rescheduling"
                        )
                )
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString()
        );
        assertEquals("CANCELLED", cancellation.path("status").asString());
        assertNotification(
                "appointment:cancelled:" + replacementAppointmentId,
                "APPOINTMENT_CANCELLED",
                "APPOINTMENT_CANCELLATION"
        );
        assertCancelledReminders(replacementAppointmentId);
        assertEquals(
                "Workflow cancellation after rescheduling",
                cancellation.path("cancellationReason").asString()
        );

        JsonNode replacementAudit = appointmentAudit(
                patient.accessToken(),
                replacementAppointmentId
        );
        assertTrue(hasEvent(replacementAudit.path("content"), "BOOKED"));
        assertTrue(hasEvent(replacementAudit.path("content"), "CANCELLED"));

        JsonNode cancelledAppointments = dataOf(
                mockMvc.perform(
                                get(APPOINTMENTS_PATH)
                                        .param("status", "CANCELLED")
                                        .header(
                                                "Authorization",
                                                "Bearer " + patient.accessToken()
                                        )
                        )
                        .andExpect(status().isOk())
                        .andReturn()
        );
        assertEquals(2, cancelledAppointments.path("content").size());
    }

    @Test
    void failedRescheduleRollsBackAppointmentAndDoesNotQueueNotification()
            throws Exception {
        PatientAccount patient = createPatient();
        LocalDate date = LocalDate.now(CLINIC_ZONE).plusDays(14);
        DoctorProfile doctor = createAvailableDoctor(date);
        OffsetDateTime originalSlot = firstAvailableSlot(
                patient.accessToken(),
                doctor.getId(),
                date
        );

        JsonNode bookedAppointment = dataOf(
                book(patient.accessToken(), doctor.getId(), originalSlot)
                        .andExpect(status().isOk())
                        .andReturn()
        );
        String appointmentId = bookedAppointment.path("id").asString();

        postJson(
                APPOINTMENTS_PATH + "/" + appointmentId + "/reschedule",
                patient.accessToken(),
                new AppointmentRescheduleRequest(originalSlot.plusMinutes(5))
        ).andExpect(status().isConflict());

        JsonNode unchangedAppointment = dataOf(
                getJson(
                        APPOINTMENTS_PATH + "/" + appointmentId,
                        patient.accessToken()
                )
                        .andExpect(status().isOk())
                        .andReturn()
        );
        assertEquals("SCHEDULED", unchangedAppointment.path("status").asString());
        assertEquals(
                1,
                notificationOutboxRepository.countByRecipientUserId(
                        patient.userId()
                )
        );
        assertTrue(notificationOutboxRepository
                .findByIdempotencyKey(
                        "appointment:rescheduled:" + appointmentId
                )
                .isEmpty());
    }

    private void assertNotification(
            String idempotencyKey,
            String eventType,
            String templateKey
    ) {
        NotificationOutbox notification = notificationOutboxRepository
                .findByIdempotencyKey(idempotencyKey)
                .orElseThrow();

        assertEquals(eventType, notification.getEventType());
        assertEquals(templateKey, notification.getTemplateKey());
        assertEquals(NotificationStatus.PENDING, notification.getStatus());
    }

    private void enqueueReminders(
            String appointmentId,
            PatientAccount patient,
            String doctorName,
            OffsetDateTime appointmentStart
    ) {
        UUID id = UUID.fromString(appointmentId);
        new TransactionTemplate(transactionManager).executeWithoutResult(
                transactionStatus -> {
                    appointmentNotificationService.appointmentReminder(
                            id,
                            patient.userId(),
                            patient.email(),
                            "Workflow Patient",
                            doctorName,
                            appointmentStart,
                            "24_HOURS"
                    );
                    appointmentNotificationService.appointmentReminder(
                            id,
                            patient.userId(),
                            patient.email(),
                            "Workflow Patient",
                            doctorName,
                            appointmentStart,
                            "2_HOURS"
                    );
                }
        );
    }

    private void assertCancelledReminders(String appointmentId) {
        assertEquals(
                NotificationStatus.CANCELLED,
                notificationOutboxRepository.findByIdempotencyKey(
                        "appointment:reminder:24h:" + appointmentId
                ).orElseThrow().getStatus()
        );
        assertEquals(
                NotificationStatus.CANCELLED,
                notificationOutboxRepository.findByIdempotencyKey(
                        "appointment:reminder:2h:" + appointmentId
                ).orElseThrow().getStatus()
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
        patientProfileRepository.save(profile);

        return new PatientAccount(savedUser.getId(), email, login(email));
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
                "Workflow Appointment Doctor",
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

        weeklyScheduleRepository.save(
                new DoctorWeeklySchedule(
                        savedDoctor.getId(),
                        date.getDayOfWeek(),
                        LocalTime.of(9, 0),
                        LocalTime.of(11, 0),
                        30,
                        0
                )
        );

        return savedDoctor;
    }

    private String login(String email) throws Exception {
        MvcResult result = mockMvc.perform(
                        post("/api/v1/auth/login")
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

        JsonNode slots = dataOf(result);
        assertTrue(slots.isArray());
        assertTrue(slots.size() > 0, "The doctor should have an available slot");
        return OffsetDateTime.parse(slots.get(0).path("startAt").asString());
    }

    private ResultActions book(
            String accessToken,
            UUID doctorProfileId,
            OffsetDateTime startAt
    ) throws Exception {
        return postJson(
                APPOINTMENTS_PATH,
                accessToken,
                new AppointmentBookingRequest(
                        doctorProfileId,
                        startAt,
                        "Workflow appointment management",
                        null
                )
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

    private ResultActions getJson(String path, String accessToken)
            throws Exception {
        return mockMvc.perform(
                get(path)
                        .header("Authorization", "Bearer " + accessToken)
        );
    }

    private JsonNode appointmentAudit(
            String accessToken,
            String appointmentId
    ) throws Exception {
        return dataOf(
                getJson(
                        "/api/v1/patients/me/appointments/"
                                + appointmentId
                                + "/audit",
                        accessToken
                )
                        .andExpect(status().isOk())
                        .andReturn()
        );
    }

    private boolean hasEvent(JsonNode events, String eventType) {
        for (JsonNode event : events) {
            if (eventType.equals(event.path("eventType").asString())) {
                return true;
            }
        }
        return false;
    }

    private JsonNode findEvent(JsonNode events, String eventType) {
        for (JsonNode event : events) {
            if (eventType.equals(event.path("eventType").asString())) {
                return event;
            }
        }
        throw new AssertionError("Audit event not found: " + eventType);
    }

    private JsonNode dataOf(MvcResult result) throws Exception {
        return objectMapper
                .readTree(result.getResponse().getContentAsString())
                .path("data");
    }

    private record PatientAccount(
            UUID userId,
            String email,
            String accessToken
    ) {
    }
}
