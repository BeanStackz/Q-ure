package com.beanstack.qure.appointment.application;

import com.beanstack.qure.appointment.api.dto.AppointmentBookingRequest;
import com.beanstack.qure.appointment.api.dto.AppointmentResponse;
import com.beanstack.qure.appointment.exception.*;
import com.beanstack.qure.appointment.domain.Appointment;
import com.beanstack.qure.appointment.domain.AppointmentStatus;
import com.beanstack.qure.appointment.infrastructure.AppointmentRepository;
import com.beanstack.qure.audit.application.AppointmentAuditService;
import com.beanstack.qure.audit.domain.AppointmentAuditEventType;
import com.beanstack.qure.doctor.api.dto.DoctorAvailableSlotResponse;
import com.beanstack.qure.doctor.application.DoctorAvailabilityService;
import com.beanstack.qure.doctor.application.DoctorBookingLockService;

import com.beanstack.qure.identity.domain.Role;
import com.beanstack.qure.identity.domain.User;
import com.beanstack.qure.identity.infrastructure.UserRepository;

import com.beanstack.qure.patient.domain.PatientProfile;
import com.beanstack.qure.patient.infrastructure.PatientProfileRepository;
import com.beanstack.qure.notification.service.AppointmentNotificationService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

@Service
public class AppointmentBookingService {

    private static final List<AppointmentStatus> BLOCKING_STATUSES =
            List.of(
                    AppointmentStatus.SCHEDULED,
                    AppointmentStatus.CHECKED_IN,
                    AppointmentStatus.IN_PROGRESS
            );

    private final AppointmentRepository appointmentRepository;
    private final UserRepository userRepository;
    private final PatientProfileRepository patientProfileRepository;
    private final DoctorBookingLockService doctorBookingLockService;
    private final DoctorAvailabilityService doctorAvailabilityService;
    private final AppointmentAuditService appointmentAuditService;
    private final AppointmentNotificationService appointmentNotificationService;
    private final ZoneId clinicZoneId;

    public AppointmentBookingService(
            AppointmentRepository appointmentRepository,
            UserRepository userRepository,
            AppointmentAuditService appointmentAuditService,
            PatientProfileRepository patientProfileRepository,
            DoctorBookingLockService doctorBookingLockService,
            DoctorAvailabilityService doctorAvailabilityService,
            AppointmentNotificationService appointmentNotificationService,
            ZoneId clinicZoneId
    ) {
        this.appointmentRepository = appointmentRepository;
        this.userRepository = userRepository;
        this.appointmentAuditService = appointmentAuditService;
        this.patientProfileRepository = patientProfileRepository;
        this.doctorBookingLockService = doctorBookingLockService;
        this.doctorAvailabilityService = doctorAvailabilityService;
        this.appointmentNotificationService = appointmentNotificationService;
        this.clinicZoneId = clinicZoneId;
    }

    @Transactional
    public AppointmentResponse bookAppointment(
            UUID patientUserId,
            AppointmentBookingRequest request
    ) {
        return bookAppointmentInternal(patientUserId, request, true);
    }

    AppointmentResponse bookAppointmentInternal(
            UUID patientUserId,
            AppointmentBookingRequest request,
            boolean sendConfirmation
    ) {
        // 1. Validate the patient's identity account.
        User patientUser = userRepository.findById(patientUserId)
                .orElseThrow(() -> new PatientBookingNotAllowedException(
                        "Patient account was not found"
                ));

        if (!request.startAt().isAfter(
                java.time.OffsetDateTime.now(clinicZoneId)
        )) {
            throw new AppointmentSlotUnavailableException(
                    "Cannot book an appointment in the past"
            );
        }

        if (patientUser.getRole() != Role.PATIENT
                || !patientUser.isActive()
                || !patientUser.isEmailVerified()) {
            throw new PatientBookingNotAllowedException(
                    "Patient account is not eligible to book appointments"
            );
        }

        // 2. Resolve the patient's profile.
        PatientProfile patientProfile =
                patientProfileRepository.findByUserId(patientUserId)
                        .orElseThrow(() -> new PatientProfileRequiredException(
                                "Complete your patient profile before booking"
                        ));

        // 3. Derive the requested clinic-local date.
        LocalDate appointmentDate = request.startAt()
                .atZoneSameInstant(clinicZoneId)
                .toLocalDate();

        // 4. Lock the doctor row for the duration of this transaction.
        var doctorProfile = doctorBookingLockService
                .lockDoctorForBooking(request.doctorProfileId());

        // 5. Recalculate availability after acquiring the lock.
        List<DoctorAvailableSlotResponse> availableSlots =
                doctorAvailabilityService.getAvailableSlots(
                        doctorProfile.getId(),
                        appointmentDate
                );

        // 6. Match the requested instant against an actual generated slot.
        DoctorAvailableSlotResponse selectedSlot = availableSlots.stream()
                .filter(slot -> slot.startAt().toInstant()
                        .equals(request.startAt().toInstant()))
                .findFirst()
                .orElseThrow(() -> new AppointmentSlotUnavailableException(
                        "The requested appointment slot is no longer available"
                ));

        // 7. Additional active appointment overlap check.
        boolean overlappingAppointment =
                appointmentRepository
                        .existsByDoctorProfileIdAndStatusInAndStartAtLessThanAndEndAtGreaterThan(
                                doctorProfile.getId(),
                                BLOCKING_STATUSES,
                                selectedSlot.endAt(),
                                selectedSlot.startAt()
                        );

        if (overlappingAppointment) {
            throw new AppointmentSlotUnavailableException(
                    "The requested appointment slot has already been booked"
            );
        }

        // 8. Create and persist the appointment.
        Appointment appointment = new Appointment(
                patientProfile.getId(),
                doctorProfile.getId(),
                selectedSlot.startAt(),
                selectedSlot.endAt(),
                doctorProfile.getConsultationFee(),
                normalize(request.reasonForVisit()),
                normalize(request.patientNotes())
        );

        Appointment savedAppointment =
                appointmentRepository.saveAndFlush(appointment);

        appointmentAuditService.recordEvent(
                savedAppointment.getId(),
                patientUserId,
                AppointmentAuditEventType.BOOKED,
                null,
                AppointmentStatus.SCHEDULED,
                null,
                null,
                OffsetDateTime.now(clinicZoneId)
        );

        if (sendConfirmation) {
            appointmentNotificationService.bookingConfirmation(
                    savedAppointment.getId(),
                    patientUser.getId(),
                    patientUser.getEmail(),
                    patientProfile.getFirstName() + " "
                            + patientProfile.getLastName(),
                    doctorProfile.getDisplayName(),
                    savedAppointment.getStartAt()
            );
        }

        return toResponse(savedAppointment);
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }

    private AppointmentResponse toResponse(Appointment appointment) {
        return new AppointmentResponse(
                appointment.getId(),
                appointment.getPatientProfileId(),
                appointment.getDoctorProfileId(),
                appointment.getStartAt(),
                appointment.getEndAt(),
                appointment.getStatus(),
                appointment.getConsultationFee(),
                appointment.getReasonForVisit(),
                appointment.getPatientNotes(),
                appointment.getCreatedAt()
        );
    }
}