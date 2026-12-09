package com.beanstack.qure.config;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.bind.annotation.RequestBody;

import io.swagger.v3.oas.models.media.MediaType;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.tags.Tag;

@Configuration
public class OpenApiConfig {

    private static final Set<String> PUBLIC_ENDPOINTS = Set.of(
            "POST /api/v1/auth/register",
            "POST /api/v1/auth/register/doctor",
            "POST /api/v1/auth/login",
            "POST /api/v1/auth/refresh",
            "POST /api/v1/auth/logout",
            "POST /api/v1/auth/verify-email",
            "POST /api/v1/auth/resend-verification",
            "POST /api/v1/auth/forgot-password",
            "POST /api/v1/auth/reset-password"
    );

    private static final Map<String, Object> REQUEST_EXAMPLES = Map.ofEntries(
            Map.entry("AppointmentBookingRequest", Map.of(
                    "doctorProfileId", "7ec3f4ac-31ec-4cd7-99be-c80a98b16a42",
                    "startAt", "2026-12-15T10:00:00+05:30",
                    "reasonForVisit", "Annual health check",
                    "patientNotes", "Please call if an earlier slot becomes available."
            )),
            Map.entry("AppointmentCancellationRequest", Map.of("reason", "Unable to attend")),
            Map.entry("AppointmentRescheduleRequest", Map.of("newStartAt", "2026-12-16T11:00:00+05:30")),
            Map.entry("AllergyRequest", Map.of(
                    "substance", "Peanuts",
                    "reaction", "Hives",
                    "severity", "MODERATE",
                    "notes", "Avoid peanut products."
            )),
            Map.entry("ConditionRequest", Map.of(
                    "conditionName", "Asthma",
                    "diagnosisDate", "2024-04-15",
                    "status", "CHRONIC",
                    "notes", "Managed with prescribed inhaler."
            )),
            Map.entry("MedicalProfileRequest", Map.of(
                    "bloodGroup", "O_POSITIVE",
                    "emergencyContactName", "Alex Doe",
                    "emergencyContactPhone", "+15551234567",
                    "emergencyContactRelationship", "Sibling"
            )),
            Map.entry("MedicationRequest", Map.of(
                    "medicationName", "Example medication",
                    "dosage", "10 mg",
                    "frequency", "Once daily",
                    "route", "Oral",
                    "startDate", "2026-01-01",
                    "endDate", "2026-12-31",
                    "status", "ACTIVE",
                    "notes", "Take with food."
            )),
            Map.entry("PatientProfileRequest", Map.of(
                    "firstName", "Jordan",
                    "lastName", "Taylor",
                    "dateOfBirth", "1990-05-20",
                    "gender", "PREFER_NOT_TO_SAY",
                    "phoneNumber", "+15551234567",
                    "addressLine", "100 Example Street",
                    "city", "Example City",
                    "state", "CA",
                    "postalCode", "90001"
            )),
            Map.entry("DoctorProfileRequest", Map.of(
                    "displayName", "Dr. Alex Morgan",
                    "specialization", "Cardiology",
                    "qualifications", "MD",
                    "experienceYears", 8,
                    "bio", "Consultant cardiologist.",
                    "department", "Cardiology",
                    "consultationFee", 120.00,
                    "clinicAddress", "100 Example Street"
            )),
            Map.entry("DoctorRegistrationRequest", Map.of(
                    "email", "doctor.demo@example.com",
                    "password", "DemoPassw0rd!",
                    "profile", Map.of(
                            "displayName", "Dr. Alex Morgan",
                            "specialization", "Cardiology",
                            "qualifications", "MD",
                            "experienceYears", 8,
                            "bio", "Consultant cardiologist.",
                            "department", "Cardiology",
                            "consultationFee", 120.00,
                            "clinicAddress", "100 Example Street"
                    )
            )),
            Map.entry("WeeklyScheduleRequest", Map.of(
                    "dayOfWeek", "MONDAY",
                    "startTime", "09:00",
                    "endTime", "17:00",
                    "slotDurationMinutes", 30,
                    "bufferMinutes", 5,
                    "breaks", List.of(Map.of("startTime", "12:00", "endTime", "13:00"))
            )),
            Map.entry("ScheduleExceptionRequest", Map.of(
                    "exceptionDate", "2026-12-15",
                    "exceptionType", "CUSTOM_AVAILABILITY",
                    "reason", "Additional clinic hours",
                    "sessions", List.of(Map.of(
                            "startTime", "09:00",
                            "endTime", "12:00",
                            "slotDurationMinutes", 30,
                            "bufferMinutes", 5,
                            "breaks", List.of()
                    ))
            )),
            Map.entry("ClinicalNoteRequest", Map.of(
                    "chiefComplaint", "Example complaint (documentation test)",
                    "historyOfPresentIllness", "Synthetic history for API documentation.",
                    "examinationNotes", "Example examination notes.",
                    "assessment", "Example assessment (not a real diagnosis).",
                    "treatmentPlan", "Documentation-only sample plan.",
                    "followUpInstructions", "Example follow-up instructions."
            )),
            Map.entry("ConsultationVitalsRequest", Map.of(
                    "systolicBp", 118,
                    "diastolicBp", 76,
                    "heartRate", 72,
                    "temperatureCelsius", 36.8,
                    "respiratoryRate", 16,
                    "oxygenSaturation", 98.0,
                    "heightCm", 170.0,
                    "weightKg", 68.0
            )),
            Map.entry("ConsultationDiagnosisRequest", Map.of(
                    "diagnosisName", "Example diagnosis (documentation only)",
                    "diagnosisType", "PRIMARY",
                    "clinicalNotes", "Synthetic documentation example."
            )),
            Map.entry("PrescriptionItemRequest", Map.of(
                    "medicineName", "Documentation Sample - NOT FOR DISPENSING",
                    "strength", "TEST",
                    "dosage", "TEST ONLY",
                    "route", "TEST ONLY",
                    "frequency", "TEST ONLY",
                    "durationDays", 1,
                    "quantity", 1,
                    "instructions", "Synthetic documentation example; do not dispense."
            ))
    );

    @Bean
    public OpenAPI qureOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Q-ure API")
                        .description("""
                                REST API for the Q-ure patient booking platform.

                                OpenAPI JSON: /v3/api-docs
                                Interactive Swagger UI: /swagger-ui/index.html
                                """)
                        .version("v1"))
                .tags(List.of(
                        new Tag().name("Authentication")
                                .description("Patient and doctor registration, sign-in, email verification, and session management."),
                        new Tag().name("Patient Profile")
                                .description("Patient identity profile and account summary."),
                        new Tag().name("Patient Medical History")
                                .description("Patient medical profile, allergies, conditions, and medications."),
                        new Tag().name("Patient History Access")
                                .description("Patient-controlled access grants for medical history."),
                        new Tag().name("Patient Appointments")
                                .description("Appointment booking, history, cancellation, rescheduling, and audit records."),
                        new Tag().name("Patient Consultations")
                                .description("Patient consultation history and details."),
                        new Tag().name("Patient Queue")
                                .description("Patient queue status and live queue event stream."),
                        new Tag().name("Doctor Directory")
                                .description("Search and browse approved doctors."),
                        new Tag().name("Doctor Availability")
                                .description("Find available appointment slots for a doctor."),
                        new Tag().name("Doctor Profile")
                                .description("Doctor's own profile."),
                        new Tag().name("Doctor Appointments")
                                .description("Doctor daily appointments, visit actions, and audit history."),
                        new Tag().name("Doctor Queue")
                                .description("Doctor queue status and patient flow controls."),
                        new Tag().name("Doctor Scheduling")
                                .description("Recurring schedules and date-specific schedule exceptions."),
                        new Tag().name("Doctor Consultations")
                                .description("Clinical notes, vitals, diagnoses, amendments, and prescriptions."),
                        new Tag().name("AI Assistance")
                                .description("Doctor-reviewed AI consultation and patient-history summaries."),
                        new Tag().name("Administration")
                                .description("Administrative doctor and user management."),
                        new Tag().name("Notifications")
                                .description("Administrative notification delivery monitoring and retries.")
                ))
                .components(new Components()
                        .addSecuritySchemes("bearerAuth", new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }

    @Bean
    public OpenApiCustomizer publicEndpointsDoNotRequireBearerToken() {
        return openApi -> openApi.getPaths().forEach((path, pathItem) ->
                pathItem.readOperationsMap().forEach((method, operation) -> {
                    if (PUBLIC_ENDPOINTS.contains(method.name() + " " + path)) {
                        operation.setSecurity(List.of());
                    }
                }));
    }

    @Bean
    public OperationCustomizer endpointDescriptionsAndExamples() {
        return (operation, handlerMethod) -> {
            String summary = humanize(handlerMethod.getMethod().getName());
            String tag = tagFor(handlerMethod.getBeanType());

            if (operation.getSummary() == null) {
                operation.setSummary(summary);
            }
            if (operation.getDescription() == null) {
                operation.setDescription(
                        "Use this endpoint to " + summary.toLowerCase()
                                + " in the " + tag + " API."
                );
            }
            operation.setTags(List.of(tag));

            Class<?> requestType = List.of(handlerMethod.getMethodParameters()).stream()
                    .filter(parameter -> parameter.hasParameterAnnotation(RequestBody.class))
                    .map(parameter -> parameter.getParameterType())
                    .findFirst()
                    .orElse(null);
            if (requestType != null && REQUEST_EXAMPLES.containsKey(requestType.getSimpleName())
                    && operation.getRequestBody() != null
                    && operation.getRequestBody().getContent() != null) {
                MediaType json = operation.getRequestBody().getContent().get("application/json");
                if (json != null && json.getExample() == null
                        && (json.getExamples() == null || json.getExamples().isEmpty())) {
                    json.setExample(REQUEST_EXAMPLES.get(requestType.getSimpleName()));
                }
            }

            if (operation.getParameters() != null) {
                for (Parameter parameter : operation.getParameters()) {
                    if (parameter.getExample() == null
                            && (parameter.getExamples() == null || parameter.getExamples().isEmpty())) {
                        Object example = parameterExample(parameter.getName());
                        if (example != null) {
                            parameter.setExample(example);
                        }
                    }
                }
            }

            return operation;
        };
    }

    private static String humanize(String methodName) {
        String words = methodName.replaceAll("([a-z0-9])([A-Z])", "$1 $2");
        return Character.toUpperCase(words.charAt(0)) + words.substring(1);
    }

    private static String tagFor(Class<?> controllerType) {
        return switch (controllerType.getSimpleName()) {
            case "AuthController", "IdentityEmailController" -> "Authentication";
            case "PatientController", "PatientSummaryController" -> "Patient Profile";
            case "MedicalHistoryController", "MedicalProfileController" ->
                    "Patient Medical History";
            case "PatientHistoryAccessGrantController" -> "Patient History Access";
            case "AppointmentController" -> "Patient Appointments";
            case "PatientConsultationHistoryController" -> "Patient Consultations";
            case "PatientQueueController" -> "Patient Queue";
            case "DoctorDirectoryController" -> "Doctor Directory";
            case "DoctorAvailabilityController" -> "Doctor Availability";
            case "DoctorController" -> "Doctor Profile";
            case "DoctorAppointmentController" -> "Doctor Appointments";
            case "DoctorQueueController" -> "Doctor Queue";
            case "DoctorScheduleController", "DoctorScheduleExceptionController" ->
                    "Doctor Scheduling";
            case "DoctorClinicalRecordController",
                    "DoctorConsultationVitalsController",
                    "DoctorPrescriptionController" -> "Doctor Consultations";
            case "DoctorAiSummaryController",
                    "DoctorPatientHistorySummaryController" -> "AI Assistance";
            case "AdminUserController", "AdminDoctorController" -> "Administration";
            case "AdminNotificationController" -> "Notifications";
            default -> "Administration";
        };
    }

    private static Object parameterExample(String name) {
        return switch (name) {
            case "page" -> 0;
            case "size" -> 10;
            case "date", "startDate", "endDate" -> "2026-12-01";
            case "doctorProfileId", "appointmentId", "scheduleId", "exceptionId", "id", "entryId" ->
                    "7ec3f4ac-31ec-4cd7-99be-c80a98b16a42";
            case "specialization", "department", "search" -> "cardiology";
            default -> null;
        };
    }
}
