
package com.beanstack.qure.doctor.application;

import com.beanstack.qure.appointment.domain.Appointment;
import com.beanstack.qure.appointment.domain.AppointmentStatus;
import com.beanstack.qure.appointment.infrastructure.AppointmentRepository;
import com.beanstack.qure.audit.application.AppointmentAuditService;
import com.beanstack.qure.audit.domain.AppointmentAuditEventType;
import com.beanstack.qure.appointment.exception.AppointmentNotFoundException;
import com.beanstack.qure.common.exception.AppointmentStatusTransitionException;
import com.beanstack.qure.consultation.domain.Consultation;
import com.beanstack.qure.consultation.infrastructure.ConsultationRepository;
import com.beanstack.qure.doctor.exception.DoctorAccountNotFoundException;
import com.beanstack.qure.doctor.exception.DoctorProfileNotFoundException;
import com.beanstack.qure.doctor.exception.InvalidDoctorAccountException;

import com.beanstack.qure.doctor.domain.DoctorProfile;
import com.beanstack.qure.doctor.domain.DoctorProfileStatus;
import com.beanstack.qure.doctor.infrastructure.DoctorProfileRepository;

import com.beanstack.qure.identity.domain.Role;
import com.beanstack.qure.identity.domain.User;
import com.beanstack.qure.identity.infrastructure.UserRepository;
import com.beanstack.qure.queue.application.QueueEntryService;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.UUID;

@Service
public class DoctorAppointmentLifecycleService {

    private final AppointmentRepository appointmentRepository;
    private final DoctorProfileRepository doctorProfileRepository;
    private final UserRepository userRepository;
    private final DoctorBookingLockService doctorBookingLockService;
    private final ZoneId clinicZoneId;
    private final long noShowGraceMinutes;
    private final AppointmentAuditService appointmentAuditService;
    private final QueueEntryService queueEntryService;
    private final ConsultationRepository consultationRepository;


    public DoctorAppointmentLifecycleService(
            AppointmentRepository appointmentRepository,
            DoctorProfileRepository doctorProfileRepository,
            UserRepository userRepository,
            DoctorBookingLockService doctorBookingLockService,
            ZoneId clinicZoneId,
            @Value("${app.appointment.no-show-grace-minutes:15}")
            long noShowGraceMinutes,
            QueueEntryService queueEntryService,
            ConsultationRepository consultationRepository,
            AppointmentAuditService appointmentAuditService
    ) {
        this.appointmentRepository = appointmentRepository;
        this.doctorProfileRepository = doctorProfileRepository;
        this.userRepository = userRepository;
        this.doctorBookingLockService = doctorBookingLockService;
        this.clinicZoneId = clinicZoneId;
        this.noShowGraceMinutes = noShowGraceMinutes;
        this.appointmentAuditService = appointmentAuditService;
        this.queueEntryService = queueEntryService;
        this.consultationRepository = consultationRepository;
    }

    @Transactional
    public void checkIn(UUID doctorUserId, UUID appointmentId) {

        OffsetDateTime now = OffsetDateTime.now(clinicZoneId);

        Appointment appointment =
                getLockedAppointment(doctorUserId, appointmentId);

        try {
            appointment.checkIn();
        } catch (IllegalStateException ex) {
            throw new AppointmentStatusTransitionException(ex.getMessage());
        }

        appointmentRepository.saveAndFlush(appointment);

        queueEntryService.createEntryForCheckIn(
                appointment,
                now
        );

        appointmentAuditService.recordEvent(
                appointment.getId(),
                doctorUserId,
                AppointmentAuditEventType.CHECKED_IN,
                AppointmentStatus.SCHEDULED,
                AppointmentStatus.CHECKED_IN,
                null,
                null,
                OffsetDateTime.now(clinicZoneId)
        );
    }

    
	@Transactional
	public void startConsultation(UUID doctorUserId, UUID appointmentId) {

		Appointment appointment =
				getLockedAppointment(doctorUserId, appointmentId);

		if (consultationRepository.existsByAppointmentId(appointmentId)) {
			throw new AppointmentStatusTransitionException(
					"A consultation already exists for this appointment"
			);
		}

		OffsetDateTime now = OffsetDateTime.now(clinicZoneId);

		try {
			appointment.startConsultation();
		} catch (IllegalStateException ex) {
			throw new AppointmentStatusTransitionException(ex.getMessage());
		}

		appointmentRepository.saveAndFlush(appointment);

		Consultation consultation = new Consultation(
				appointment.getId(),
				appointment.getPatientProfileId(),
				appointment.getDoctorProfileId(),
				now.toInstant()
		);

		consultationRepository.saveAndFlush(consultation);

		queueEntryService.startConsultationForAppointment(
				appointment.getId(),
				now
		);

		appointmentAuditService.recordEvent(
				appointment.getId(),
				doctorUserId,
				AppointmentAuditEventType.CONSULTATION_STARTED,
				AppointmentStatus.CHECKED_IN,
				AppointmentStatus.IN_PROGRESS,
				null,
				null,
				now
		);
	}


    
	@Transactional
	public void completeConsultation(UUID doctorUserId, UUID appointmentId) {

		Appointment appointment =
				getLockedAppointment(doctorUserId, appointmentId);

		Consultation consultation = consultationRepository
				.findByAppointmentIdForUpdate(appointmentId)
				.orElseThrow(() -> new AppointmentStatusTransitionException(
						"Consultation record not found for this appointment"
				));

		OffsetDateTime now = OffsetDateTime.now(clinicZoneId);

		try {
			appointment.complete();
			consultation.complete(now.toInstant());
		} catch (IllegalStateException | IllegalArgumentException ex) {
			throw new AppointmentStatusTransitionException(ex.getMessage());
		}

		appointmentRepository.saveAndFlush(appointment);
		consultationRepository.saveAndFlush(consultation);

		queueEntryService.completeConsultationForAppointment(
				appointment.getId(),
				now
		);

		appointmentAuditService.recordEvent(
				appointment.getId(),
				doctorUserId,
				AppointmentAuditEventType.COMPLETED,
				AppointmentStatus.IN_PROGRESS,
				AppointmentStatus.COMPLETED,
				null,
				null,
				now
		);
	}


    @Transactional
    public void markNoShow(UUID doctorUserId, UUID appointmentId) {

        Appointment appointment =
                getLockedAppointment(doctorUserId, appointmentId);

        OffsetDateTime now = OffsetDateTime.now(clinicZoneId);

        if (appointment.getStatus() != AppointmentStatus.SCHEDULED) {
            throw new AppointmentStatusTransitionException(
                    "Only scheduled appointments can be marked as no-show"
            );
        }

        OffsetDateTime eligibleAt = appointment.getStartAt()
                .plusMinutes(noShowGraceMinutes);

        if (now.isBefore(eligibleAt)) {
            throw new AppointmentStatusTransitionException(
                    "Appointment can be marked as no-show only after "
                            + noShowGraceMinutes
                            + " minutes from its scheduled start time"
            );
        }

        try {
            appointment.markNoShow();
        } catch (IllegalStateException ex) {
            throw new AppointmentStatusTransitionException(ex.getMessage());
        }

        appointmentRepository.saveAndFlush(appointment);

        appointmentAuditService.recordEvent(
                appointment.getId(),
                doctorUserId,
                AppointmentAuditEventType.NO_SHOW,
                AppointmentStatus.SCHEDULED,
                AppointmentStatus.NO_SHOW,
                null,
                null,
                now
        );
    }

    private Appointment getLockedAppointment(
            UUID doctorUserId,
            UUID appointmentId
    ) {
        DoctorProfile doctorProfile =
                getAuthorizedDoctorProfile(doctorUserId);

        // First read is used only to establish that this appointment
        // belongs to the authenticated doctor's profile.
        Appointment existing = appointmentRepository
                .findByIdAndDoctorProfileId(
                        appointmentId,
                        doctorProfile.getId()
                )
                .orElseThrow(AppointmentNotFoundException::new);

        // Maintain the same lock order used by booking and cancellation.
        doctorBookingLockService.lockDoctorForBooking(
                existing.getDoctorProfileId()
        );

        // Reload the appointment while holding its row lock.
        return appointmentRepository
                .findByIdAndDoctorProfileIdForUpdate(
                        appointmentId,
                        doctorProfile.getId()
                )
                .orElseThrow(AppointmentNotFoundException::new);
    }

    private DoctorProfile getAuthorizedDoctorProfile(UUID doctorUserId) {

        User doctorUser = userRepository.findById(doctorUserId)
                .orElseThrow(DoctorAccountNotFoundException::new);

        if (doctorUser.getRole() != Role.DOCTOR
                || !doctorUser.isActive()
                || !doctorUser.isEmailVerified()) {
            throw new InvalidDoctorAccountException(
                    "Doctor account is not eligible to manage appointments"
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
}
