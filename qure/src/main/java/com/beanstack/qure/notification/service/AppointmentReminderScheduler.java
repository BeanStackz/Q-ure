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

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(
        name = "app.notification.worker.enabled",
        havingValue = "true"
)
public class AppointmentReminderScheduler {

    private final AppointmentRepository appointmentRepository;
    private final PatientProfileRepository patientProfileRepository;
    private final DoctorProfileRepository doctorProfileRepository;
    private final UserRepository userRepository;
    private final AppointmentNotificationService appointmentNotificationService;
    private final ZoneId clinicZoneId;

    @Scheduled(
            fixedDelayString =
                    "${app.notification.reminders.scan-interval-ms:60000}"
    )
    @Transactional
    public void scanUpcomingAppointments() {

        OffsetDateTime now = OffsetDateTime.now(clinicZoneId);

        List<Appointment> appointments =
                appointmentRepository.findUpcomingAppointments(
                        AppointmentStatus.SCHEDULED,
                        now,
                        now.plusHours(24)
                );

        for (Appointment appointment : appointments) {
            processAppointment(appointment, now);
        }
    }

    private void processAppointment(
            Appointment appointment,
            OffsetDateTime now
    ) {
        PatientProfile patient = patientProfileRepository
                .findById(appointment.getPatientProfileId())
                .orElse(null);

        if (patient == null) {
            log.warn(
                    "Patient profile missing for appointment {}",
                    appointment.getId()
            );
            return;
        }

        DoctorProfile doctor = doctorProfileRepository
                .findById(appointment.getDoctorProfileId())
                .orElse(null);

        if (doctor == null) {
            log.warn(
                    "Doctor profile missing for appointment {}",
                    appointment.getId()
            );
            return;
        }

        User patientUser = userRepository
                .findById(patient.getUserId())
                .orElse(null);

        if (patientUser == null
                || !patientUser.isActive()
                || !patientUser.isEmailVerified()) {
            return;
        }

        String patientName = patient.getFirstName()
                + " " + patient.getLastName();

        OffsetDateTime appointmentStart = appointment.getStartAt();

        if (!appointmentStart.isAfter(now.plusHours(2))) {
            appointmentNotificationService.appointmentReminder(
                    appointment.getId(),
                    patientUser.getId(),
                    patientUser.getEmail(),
                    patientName,
                    doctor.getDisplayName(),
                    appointmentStart,
                    "2_HOURS"
            );
        } else {
            appointmentNotificationService.appointmentReminder(
                    appointment.getId(),
                    patientUser.getId(),
                    patientUser.getEmail(),
                    patientName,
                    doctor.getDisplayName(),
                    appointmentStart,
                    "24_HOURS"
            );
        }
    }
}