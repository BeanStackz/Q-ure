package com.beanstack.qure.notification.service;

import com.beanstack.qure.appointment.domain.Appointment;
import com.beanstack.qure.appointment.domain.AppointmentStatus;
import com.beanstack.qure.appointment.infrastructure.AppointmentRepository;
import com.beanstack.qure.doctor.domain.DoctorProfile;
import com.beanstack.qure.doctor.infrastructure.DoctorProfileRepository;
import com.beanstack.qure.identity.domain.User;
import com.beanstack.qure.identity.infrastructure.UserRepository;
import com.beanstack.qure.patient.domain.PatientProfile;
import com.beanstack.qure.patient.infrastructure.PatientProfileRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AppointmentReminderSchedulerTest {

    private static final ZoneId CLINIC_ZONE = ZoneId.of("Asia/Kolkata");

    private final AppointmentRepository appointmentRepository =
            mock(AppointmentRepository.class);
    private final PatientProfileRepository patientProfileRepository =
            mock(PatientProfileRepository.class);
    private final DoctorProfileRepository doctorProfileRepository =
            mock(DoctorProfileRepository.class);
    private final UserRepository userRepository =
            mock(UserRepository.class);
    private final AppointmentNotificationService notificationService =
            mock(AppointmentNotificationService.class);

    private final AppointmentReminderScheduler scheduler =
            new AppointmentReminderScheduler(
                    appointmentRepository,
                    patientProfileRepository,
                    doctorProfileRepository,
                    userRepository,
                    notificationService,
                    CLINIC_ZONE
            );

    private final UUID appointmentId = UUID.randomUUID();
    private final UUID patientProfileId = UUID.randomUUID();
    private final UUID doctorProfileId = UUID.randomUUID();
    private final UUID patientUserId = UUID.randomUUID();

    private Appointment appointment;

    @BeforeEach
    void setUp() {
        appointment = mock(Appointment.class);
        PatientProfile patient = mock(PatientProfile.class);
        DoctorProfile doctor = mock(DoctorProfile.class);
        User user = mock(User.class);

        when(appointment.getId()).thenReturn(appointmentId);
        when(appointment.getPatientProfileId()).thenReturn(patientProfileId);
        when(appointment.getDoctorProfileId()).thenReturn(doctorProfileId);
        when(patient.getUserId()).thenReturn(patientUserId);
        when(patient.getFirstName()).thenReturn("Patient");
        when(patient.getLastName()).thenReturn("Name");
        when(doctor.getDisplayName()).thenReturn("Doctor Name");
        when(user.getId()).thenReturn(patientUserId);
        when(user.getEmail()).thenReturn("patient@example.com");
        when(user.isActive()).thenReturn(true);
        when(user.isEmailVerified()).thenReturn(true);

        when(appointmentRepository.findUpcomingAppointments(
                eq(AppointmentStatus.SCHEDULED),
                any(OffsetDateTime.class),
                any(OffsetDateTime.class)
        )).thenReturn(List.of(appointment));
        when(patientProfileRepository.findById(patientProfileId))
                .thenReturn(Optional.of(patient));
        when(doctorProfileRepository.findById(doctorProfileId))
                .thenReturn(Optional.of(doctor));
        when(userRepository.findById(patientUserId))
                .thenReturn(Optional.of(user));
    }

    @Test
    void queuesOnlyTwoHourReminderWhenAppointmentIsAlreadyWithinTwoHours() {
        OffsetDateTime start = OffsetDateTime.now(CLINIC_ZONE).plusHours(1);
        when(appointment.getStartAt()).thenReturn(start);

        scheduler.scanUpcomingAppointments();

        verify(notificationService).appointmentReminder(
                appointmentId,
                patientUserId,
                "patient@example.com",
                "Patient Name",
                "Doctor Name",
                start,
                "2_HOURS"
        );
        verify(notificationService, never()).appointmentReminder(
                eq(appointmentId),
                eq(patientUserId),
                eq("patient@example.com"),
                eq("Patient Name"),
                eq("Doctor Name"),
                any(OffsetDateTime.class),
                eq("24_HOURS")
        );
    }

    @Test
    void queuesOnlyTwentyFourHourReminderWhenAppointmentIsMoreThanTwoHoursAway() {
        OffsetDateTime start = OffsetDateTime.now(CLINIC_ZONE).plusHours(8);
        when(appointment.getStartAt()).thenReturn(start);

        scheduler.scanUpcomingAppointments();

        verify(notificationService).appointmentReminder(
                appointmentId,
                patientUserId,
                "patient@example.com",
                "Patient Name",
                "Doctor Name",
                start,
                "24_HOURS"
        );
        verify(notificationService, never()).appointmentReminder(
                eq(appointmentId),
                eq(patientUserId),
                eq("patient@example.com"),
                eq("Patient Name"),
                eq("Doctor Name"),
                any(OffsetDateTime.class),
                eq("2_HOURS")
        );
    }
}
