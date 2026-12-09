package com.beanstack.qure.doctor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import com.beanstack.qure.appointment.domain.Appointment;
import com.beanstack.qure.appointment.infrastructure.AppointmentRepository;
import com.beanstack.qure.consultation.api.dto.ClinicalNoteRequest;
import com.beanstack.qure.consultation.api.dto.ConsultationDiagnosisRequest;
import com.beanstack.qure.consultation.domain.Consultation;
import com.beanstack.qure.consultation.domain.ConsultationStatus;
import com.beanstack.qure.consultation.domain.DiagnosisType;
import com.beanstack.qure.consultation.infrastructure.ConsultationRepository;
import com.beanstack.qure.doctor.domain.DoctorProfile;
import com.beanstack.qure.doctor.infrastructure.DoctorProfileRepository;
import com.beanstack.qure.identity.api.dto.LoginRequest;
import com.beanstack.qure.identity.domain.Role;
import com.beanstack.qure.identity.domain.User;
import com.beanstack.qure.identity.infrastructure.UserRepository;
import com.beanstack.qure.notification.provider.EmailProvider;
import com.beanstack.qure.patient.domain.PatientProfile;
import com.beanstack.qure.patient.infrastructure.PatientProfileRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"test", "workflow-persistent"})
class DoctorVisitQueueWorkflowTest {

    private static final String PASSWORD = "Workflow-Test-123!";
    private static final ZoneId CLINIC_ZONE = ZoneId.of("Asia/Kolkata");
    private static final String DOCTOR_APPOINTMENTS_PATH =
            "/api/v1/doctors/me/appointments";
    private static final String DOCTOR_QUEUE_PATH =
            "/api/v1/doctors/me/queue";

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

    @Autowired
    private PatientProfileRepository patientProfileRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private ConsultationRepository consultationRepository;

    @MockitoBean
    private EmailProvider emailProvider;

    @Test
    void doctorCanRunVisitLifecycleAndReadQueueState() throws Exception {
        DoctorAccount doctor = createDoctor();
        PatientProfile patient = createPatient();
        LocalDate today = LocalDate.now(CLINIC_ZONE);
        OffsetDateTime appointmentStart = today
                .atTime(LocalTime.of(9, 0))
                .atZone(CLINIC_ZONE)
                .toOffsetDateTime();
        Appointment appointment = saveAppointment(
                patient,
                doctor.profile(),
                appointmentStart,
                "Workflow consultation"
        );
        String appointmentId = appointment.getId().toString();
        String appointmentPath =
                DOCTOR_APPOINTMENTS_PATH + "/" + appointmentId;

        mockMvc.perform(
                        get(appointmentPath + "/consultation")
                                .header(
                                        "Authorization",
                                        "Bearer " + doctor.accessToken()
                                )
                )
                .andExpect(status().isNotFound());

        mockMvc.perform(
                        patch(appointmentPath + "/check-in")
                                .header(
                                        "Authorization",
                                        "Bearer " + doctor.accessToken()
                                )
                )
                .andExpect(status().isNoContent());

        JsonNode queueAfterCheckIn = dataOf(
                getJson(DOCTOR_QUEUE_PATH + "/today", doctor.accessToken())
                        .andExpect(status().isOk())
                        .andReturn()
        );
        assertEquals(today.toString(), queueAfterCheckIn.path("queueDate").asString());
        assertEquals(1, queueAfterCheckIn.path("entries").size());
        JsonNode waitingEntry = queueAfterCheckIn.path("entries").get(0);
        assertEquals("WAITING", waitingEntry.path("status").asString());
        assertEquals(appointmentId, waitingEntry.path("appointmentId").asString());
        assertEquals(1, waitingEntry.path("queueNumber").asInt());

        JsonNode waitingPatients = dataOf(
                getJson(
                        DOCTOR_QUEUE_PATH + "/today/waiting",
                        doctor.accessToken()
                )
                        .andExpect(status().isOk())
                        .andReturn()
        );
        assertEquals(1, waitingPatients.size());

        mockMvc.perform(
                        patch(appointmentPath + "/start")
                                .header(
                                        "Authorization",
                                        "Bearer " + doctor.accessToken()
                                )
                )
                .andExpect(status().isNoContent());

        JsonNode currentPatient = dataOf(
                getJson(
                        DOCTOR_QUEUE_PATH + "/today/current",
                        doctor.accessToken()
                )
                        .andExpect(status().isOk())
                        .andReturn()
        );
        assertEquals("IN_CONSULTATION", currentPatient.path("status").asString());
        assertEquals(
                appointmentId,
                currentPatient.path("appointmentId").asString()
        );
        Consultation consultation = consultationRepository
                .findByAppointmentId(UUID.fromString(appointmentId))
                .orElseThrow();
        assertEquals(
                ConsultationStatus.IN_PROGRESS,
                consultation.getStatus()
        );
        JsonNode consultationId = dataOf(
                getJson(
                        appointmentPath + "/consultation",
                        doctor.accessToken()
                )
                        .andExpect(status().isOk())
                        .andReturn()
        );
        assertEquals(
                consultation.getId().toString(),
                consultationId.asString()
        );

        DoctorAccount otherDoctor = createDoctor();
        mockMvc.perform(
                        get(appointmentPath + "/consultation")
                                .header(
                                        "Authorization",
                                        "Bearer " + otherDoctor.accessToken()
                                )
                )
                .andExpect(status().isNotFound());

        String consultationPath = "/api/v1/doctors/me/consultations/"
                + consultation.getId();
        mockMvc.perform(
                        put(consultationPath + "/clinical-note")
                                .header(
                                        "Authorization",
                                        "Bearer " + doctor.accessToken()
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsBytes(
                                        new ClinicalNoteRequest(
                                                "Persistent cough",
                                                "Cough for three days",
                                                "Lungs clear",
                                                "Likely viral infection",
                                                "Rest and fluids",
                                                "Return if symptoms worsen"
                                        )
                                ))
                )
                .andExpect(status().isOk());

        mockMvc.perform(
                        post(consultationPath + "/diagnoses")
                                .header(
                                        "Authorization",
                                        "Bearer " + doctor.accessToken()
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsBytes(
                                        new ConsultationDiagnosisRequest(
                                                "Acute upper respiratory infection",
                                                null,
                                                null,
                                                DiagnosisType.PRIMARY,
                                                "Symptoms consistent with viral URI"
                                        )
                                ))
                )
                .andExpect(status().isOk());

        JsonNode clinicalRecords = dataOf(
                getJson(
                        consultationPath + "/clinical-records",
                        doctor.accessToken()
                )
                        .andExpect(status().isOk())
                        .andReturn()
        );
        assertEquals(
                "Persistent cough",
                clinicalRecords.path("clinicalNote")
                        .path("chiefComplaint")
                        .asString()
        );
        assertEquals(1, clinicalRecords.path("diagnoses").size());
        assertEquals(
                "Acute upper respiratory infection",
                clinicalRecords.path("diagnoses")
                        .get(0)
                        .path("diagnosisName")
                        .asString()
        );

        mockMvc.perform(
                        patch(appointmentPath + "/complete")
                                .header(
                                        "Authorization",
                                        "Bearer " + doctor.accessToken()
                                )
                )
                .andExpect(status().isNoContent());
        assertEquals(
                ConsultationStatus.COMPLETED,
                consultationRepository
                        .findByAppointmentId(UUID.fromString(appointmentId))
                        .orElseThrow()
                        .getStatus()
        );

        mockMvc.perform(
                        put(consultationPath + "/clinical-note")
                                .header(
                                        "Authorization",
                                        "Bearer " + doctor.accessToken()
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsBytes(
                                        new ClinicalNoteRequest(
                                                "Updated complaint",
                                                null,
                                                null,
                                                null,
                                                null,
                                                null
                                        )
                                ))
                )
                .andExpect(status().isConflict());

        JsonNode queueEntry = dataOf(
                getJson(
                        DOCTOR_QUEUE_PATH + "/today/entries/"
                                + waitingEntry.path("id").asString(),
                        doctor.accessToken()
                )
                        .andExpect(status().isOk())
                        .andReturn()
        );
        assertEquals("COMPLETED", queueEntry.path("status").asString());

        JsonNode statistics = dataOf(
                getJson(
                        DOCTOR_QUEUE_PATH + "/today/statistics",
                        doctor.accessToken()
                )
                        .andExpect(status().isOk())
                        .andReturn()
        );
        assertEquals(1, statistics.path("totalPatients").asInt());
        assertEquals(0, statistics.path("waiting").asInt());
        assertEquals(0, statistics.path("inConsultation").asInt());
        assertEquals(1, statistics.path("completed").asInt());

        OffsetDateTime noShowStart =
                OffsetDateTime.now(CLINIC_ZONE).minusHours(2);
        Appointment noShowAppointment = saveAppointment(
                patient,
                doctor.profile(),
                noShowStart,
                "Workflow no-show"
        );
        String noShowId = noShowAppointment.getId().toString();
        mockMvc.perform(
                        patch(
                                DOCTOR_APPOINTMENTS_PATH + "/" + noShowId
                                        + "/no-show"
                        )
                                .header(
                                        "Authorization",
                                        "Bearer " + doctor.accessToken()
                                )
                )
                .andExpect(status().isNoContent());

        JsonNode noShowDetails = objectMapper.readTree(
                getJson(
                        DOCTOR_APPOINTMENTS_PATH + "/" + noShowId,
                        doctor.accessToken()
                )
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString()
        );
        assertEquals("NO_SHOW", noShowDetails.path("status").asString());
    }

    @Test
    void exposesCategorizedOpenApiDocumentWithoutAuthentication() throws Exception {
        JsonNode openApi = objectMapper.readTree(
                mockMvc.perform(get("/v3/api-docs"))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString()
        );
        assertEquals("Q-ure API", openApi.path("info").path("title").asString());
        JsonNode consultationLookup = openApi
                .path("paths")
                .path("/api/v1/doctors/me/appointments/{appointmentId}/consultation")
                .path("get");
        assertFalse(consultationLookup.isMissingNode());
        assertEquals(
                "Doctor Appointments",
                consultationLookup.path("tags").get(0).asString()
        );
        assertFalse(
                consultationLookup.path("responses").path("200")
                        .path("content").isMissingNode()
        );
        assertFalse(
                consultationLookup.path("responses").path("200")
                        .path("content").path("*/*").path("schema").isMissingNode()
        );

        JsonNode profileUpdate = openApi.path("paths")
                .path("/api/v1/patients/me").path("put");
        assertEquals(
                "Jordan",
                profileUpdate.path("requestBody").path("content")
                        .path("application/json").path("example")
                        .path("firstName").asString()
        );
    }

    private DoctorAccount createDoctor() throws Exception {
        String email = "doctor-" + UUID.randomUUID() + "@example.test";
        User user = new User(
                email,
                passwordEncoder.encode(PASSWORD),
                Role.DOCTOR
        );
        user.markEmailVerified();
        User savedUser = userRepository.save(user);

        DoctorProfile profile = new DoctorProfile(
                savedUser.getId(),
                "Workflow Queue Doctor",
                "General Practice",
                "MBBS",
                10,
                null,
                null,
                new BigDecimal("50.00"),
                null
        );
        profile.approve();
        DoctorProfile savedProfile = doctorProfileRepository.save(profile);

        return new DoctorAccount(savedProfile, login(email));
    }

    private PatientProfile createPatient() {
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
                "Queue Patient",
                LocalDate.of(1990, 1, 1),
                null,
                null,
                null,
                null,
                null,
                null
        );
        return patientProfileRepository.save(profile);
    }

    private Appointment saveAppointment(
            PatientProfile patient,
            DoctorProfile doctor,
            OffsetDateTime startAt,
            String reason
    ) {
        return appointmentRepository.saveAndFlush(
                new Appointment(
                        patient.getId(),
                        doctor.getId(),
                        startAt,
                        startAt.plusMinutes(30),
                        new BigDecimal("50.00"),
                        reason,
                        null
                )
        );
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

    private org.springframework.test.web.servlet.ResultActions getJson(
            String path,
            String accessToken
    ) throws Exception {
        return mockMvc.perform(
                get(path)
                        .header("Authorization", "Bearer " + accessToken)
        );
    }

    private JsonNode dataOf(MvcResult result) throws Exception {
        return objectMapper
                .readTree(result.getResponse().getContentAsString())
                .path("data");
    }

    private record DoctorAccount(
            DoctorProfile profile,
            String accessToken
    ) {
    }
}
