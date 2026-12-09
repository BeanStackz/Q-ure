
package com.beanstack.qure.doctor.application;

import com.beanstack.qure.appointment.domain.Appointment;
import com.beanstack.qure.appointment.domain.AppointmentStatus;
import com.beanstack.qure.appointment.infrastructure.AppointmentRepository;

import com.beanstack.qure.appointment.exception.AppointmentNotFoundException;
import com.beanstack.qure.consultation.infrastructure.ConsultationRepository;
import com.beanstack.qure.doctor.exception.DoctorAccountNotFoundException;
import com.beanstack.qure.doctor.exception.DoctorProfileNotFoundException;
import com.beanstack.qure.doctor.exception.InvalidDoctorAccountException;

import com.beanstack.qure.doctor.api.dto.DoctorAppointmentPageResponse;
import com.beanstack.qure.doctor.api.dto.DoctorAppointmentResponse;
import com.beanstack.qure.doctor.api.dto.DoctorDailyAppointmentResponse;
import com.beanstack.qure.doctor.domain.DoctorProfile;
import com.beanstack.qure.doctor.domain.DoctorProfileStatus;
import com.beanstack.qure.doctor.infrastructure.DoctorProfileRepository;

import com.beanstack.qure.identity.domain.Role;
import com.beanstack.qure.identity.domain.User;
import com.beanstack.qure.identity.infrastructure.UserRepository;

import com.beanstack.qure.patient.domain.PatientProfile;
import com.beanstack.qure.patient.infrastructure.PatientProfileRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class DoctorAppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final DoctorProfileRepository doctorProfileRepository;
    private final PatientProfileRepository patientProfileRepository;
    private final UserRepository userRepository;
    private final ConsultationRepository consultationRepository;
    private final ZoneId clinicZoneId;

    public DoctorAppointmentService(
            AppointmentRepository appointmentRepository,
            DoctorProfileRepository doctorProfileRepository,
            PatientProfileRepository patientProfileRepository,
            UserRepository userRepository,
            ConsultationRepository consultationRepository,
            ZoneId clinicZoneId
    ) {
        this.appointmentRepository = appointmentRepository;
        this.doctorProfileRepository = doctorProfileRepository;
        this.patientProfileRepository = patientProfileRepository;
        this.userRepository = userRepository;
        this.consultationRepository = consultationRepository;
        this.clinicZoneId = clinicZoneId;
    }

    // Today's appointments
    public DoctorDailyAppointmentResponse getTodayAppointments(
            UUID doctorUserId
    ) {
        LocalDate today = LocalDate.now(clinicZoneId);

        return getAppointmentsByDate(doctorUserId, today);
    }

    // Appointments for a particular date
    public DoctorDailyAppointmentResponse getAppointmentsByDate(
            UUID doctorUserId,
            LocalDate date
    ) {
        DoctorProfile doctorProfile = getAuthorizedDoctorProfile(doctorUserId);

        OffsetDateTime startAt = date
                .atStartOfDay(clinicZoneId)
                .toOffsetDateTime();

        OffsetDateTime endAt = date
                .plusDays(1)
                .atStartOfDay(clinicZoneId)
                .toOffsetDateTime();

        List<Appointment> appointments =
                appointmentRepository
                        .findAllByDoctorProfileIdAndStartAtGreaterThanEqualAndStartAtLessThanOrderByStartAtAsc(
                                doctorProfile.getId(),
                                startAt,
                                endAt
                        );

        List<DoctorAppointmentResponse> responses =
                appointments.stream()
                        .map(this::mapToResponse)
                        .toList();

        return new DoctorDailyAppointmentResponse(
                date,
                responses.size(),
                countByStatus(appointments, AppointmentStatus.SCHEDULED),
                countByStatus(appointments, AppointmentStatus.CHECKED_IN),
                countByStatus(appointments, AppointmentStatus.IN_PROGRESS),
                countByStatus(appointments, AppointmentStatus.COMPLETED),
                countByStatus(appointments, AppointmentStatus.CANCELLED),
                countByStatus(appointments, AppointmentStatus.NO_SHOW),
                responses
        );
    }

    // Upcoming appointments
    public DoctorAppointmentPageResponse getUpcomingAppointments(
            UUID doctorUserId,
            int page,
            int size
    ) {
        validatePagination(page, size);

        DoctorProfile doctorProfile = getAuthorizedDoctorProfile(doctorUserId);

        List<AppointmentStatus> statuses = List.of(
                AppointmentStatus.SCHEDULED,
                AppointmentStatus.CHECKED_IN
        );

        OffsetDateTime now = OffsetDateTime.now(clinicZoneId);

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.ASC, "startAt")
        );

        Page<Appointment> appointmentPage =
                appointmentRepository
                        .findAllByDoctorProfileIdAndStatusInAndStartAtGreaterThanEqualOrderByStartAtAsc(
                                doctorProfile.getId(),
                                statuses,
                                now,
                                pageable
                        );

        return mapToPageResponse(appointmentPage);
    }

    // All appointments with pagination
    public DoctorAppointmentPageResponse getAllAppointments(
            UUID doctorUserId,
            int page,
            int size
    ) {
        validatePagination(page, size);

        DoctorProfile doctorProfile = getAuthorizedDoctorProfile(doctorUserId);

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.ASC, "startAt")
        );

        Page<Appointment> appointmentPage =
                appointmentRepository
                        .findAllByDoctorProfileIdOrderByStartAtAsc(
                                doctorProfile.getId(),
                                pageable
                        );

        return mapToPageResponse(appointmentPage);
    }

    // Individual appointment details
    public DoctorAppointmentResponse getAppointmentDetails(
            UUID doctorUserId,
            UUID appointmentId
    ) {
        DoctorProfile doctorProfile = getAuthorizedDoctorProfile(doctorUserId);

        Appointment appointment = appointmentRepository
                .findByIdAndDoctorProfileId(
                        appointmentId,
                        doctorProfile.getId()
                )
                .orElseThrow(AppointmentNotFoundException::new);

        return mapToResponse(appointment);
    }

    public UUID getAppointmentConsultationId(
            UUID doctorUserId,
            UUID appointmentId
    ) {
        DoctorProfile doctorProfile = getAuthorizedDoctorProfile(doctorUserId);

        appointmentRepository.findByIdAndDoctorProfileId(
                appointmentId,
                doctorProfile.getId()
        ).orElseThrow(AppointmentNotFoundException::new);

        return consultationRepository.findByAppointmentId(appointmentId)
                .filter(consultation -> doctorProfile.getId()
                        .equals(consultation.getDoctorProfileId()))
                .map(consultation -> consultation.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Consultation is not available for this appointment"
                ));
    }

    // Resolve and validate the authenticated doctor
    private DoctorProfile getAuthorizedDoctorProfile(UUID doctorUserId) {

        User doctorUser = userRepository.findById(doctorUserId)
                .orElseThrow(DoctorAccountNotFoundException::new);

        if (doctorUser.getRole() != Role.DOCTOR
                || !doctorUser.isActive()
                || !doctorUser.isEmailVerified()) {

            throw new InvalidDoctorAccountException(
                    "Doctor account is not eligible to access appointments"
            );
        }

        DoctorProfile doctorProfile = doctorProfileRepository
                .findByUserId(doctorUserId)
                .orElseThrow(DoctorProfileNotFoundException::new);

        if (doctorProfile.getProfileStatus() != DoctorProfileStatus.APPROVED) {
            throw new InvalidDoctorAccountException(
                    "Doctor profile is not approved"
            );
        }

        return doctorProfile;
    }

    // Map appointment and patient information
    private DoctorAppointmentResponse mapToResponse(
            Appointment appointment
    ) {
        PatientProfile patientProfile = patientProfileRepository
                .findById(appointment.getPatientProfileId())
                .orElseThrow(() -> new IllegalStateException(
                        "Patient profile missing for appointment "
                                + appointment.getId()
                ));

        String patientName =
                patientProfile.getFirstName()
                        + " "
                        + patientProfile.getLastName();

        return new DoctorAppointmentResponse(
                appointment.getId(),
                patientProfile.getId(),
                patientName,
                patientProfile.getPhoneNumber(),
                appointment.getStartAt(),
                appointment.getEndAt(),
                appointment.getStatus(),
                appointment.getConsultationFee(),
                appointment.getReasonForVisit(),
                appointment.getPatientNotes(),
                appointment.getCancellationReason(),
                appointment.getCancelledAt(),
                appointment.getCreatedAt(),
                appointment.getUpdatedAt()
        );
    }

    private DoctorAppointmentPageResponse mapToPageResponse(
            Page<Appointment> page
    ) {
        List<DoctorAppointmentResponse> content =
                page.getContent()
                        .stream()
                        .map(this::mapToResponse)
                        .toList();

        return new DoctorAppointmentPageResponse(
                content,
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isFirst(),
                page.isLast()
        );
    }

    private int countByStatus(
            List<Appointment> appointments,
            AppointmentStatus status
    ) {
        return (int) appointments.stream()
                .filter(appointment -> appointment.getStatus() == status)
                .count();
    }

    private void validatePagination(int page, int size) {
        if (page < 0) {
            throw new IllegalArgumentException(
                    "Page number cannot be negative"
            );
        }

        if (size < 1 || size > 50) {
            throw new IllegalArgumentException(
                    "Page size must be between 1 and 50"
            );
        }
    }
}
