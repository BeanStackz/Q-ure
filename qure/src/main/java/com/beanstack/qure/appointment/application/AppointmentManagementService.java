
package com.beanstack.qure.appointment.application;

import com.beanstack.qure.appointment.api.dto.AppointmentBookingRequest;
import com.beanstack.qure.appointment.api.dto.AppointmentCancellationResponse;
import com.beanstack.qure.appointment.api.dto.AppointmentRescheduleRequest;
import com.beanstack.qure.appointment.api.dto.AppointmentResponse;
import com.beanstack.qure.appointment.domain.Appointment;
import com.beanstack.qure.appointment.domain.AppointmentStatus;
import com.beanstack.qure.appointment.exception.AppointmentNotFoundException;
import com.beanstack.qure.appointment.exception.PatientProfileRequiredException;
import com.beanstack.qure.common.exception.AppointmentReschedulingNotAllowedException;
import com.beanstack.qure.appointment.exception.AppointmentCancellationNotAllowedException;
import com.beanstack.qure.appointment.infrastructure.AppointmentRepository;
import com.beanstack.qure.audit.application.AppointmentAuditService;
import com.beanstack.qure.audit.domain.AppointmentAuditEventType;
import com.beanstack.qure.patient.domain.PatientProfile;
import com.beanstack.qure.patient.infrastructure.PatientProfileRepository;
import com.beanstack.qure.doctor.application.DoctorBookingLockService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.UUID;

@Service
public class AppointmentManagementService {

    private final AppointmentRepository appointmentRepository;
    private final PatientProfileRepository patientProfileRepository;
	private final AppointmentAuditService appointmentAuditService;
    private final DoctorBookingLockService doctorBookingLockService;
    private final AppointmentBookingService appointmentBookingService;
    private final ZoneId clinicZoneId;
    private final long cancellationCutoffMinutes;

    public AppointmentManagementService(
            AppointmentRepository appointmentRepository,
            PatientProfileRepository patientProfileRepository,
			AppointmentAuditService appointmentAuditService,
            DoctorBookingLockService doctorBookingLockService,
            AppointmentBookingService appointmentBookingService,
            ZoneId clinicZoneId,
            @Value("${app.appointment.cancellation-cutoff-minutes:120}")
            long cancellationCutoffMinutes
    ) {
        this.appointmentRepository = appointmentRepository;
        this.patientProfileRepository = patientProfileRepository;
		this.appointmentAuditService = appointmentAuditService;
        this.doctorBookingLockService = doctorBookingLockService;
        this.appointmentBookingService = appointmentBookingService;
        this.clinicZoneId = clinicZoneId;
        this.cancellationCutoffMinutes = cancellationCutoffMinutes;
    }

    @Transactional
    public AppointmentCancellationResponse cancelAppointment(
            UUID patientUserId,
            UUID appointmentId,
            String reason
    ) {
        PatientProfile patientProfile = getPatientProfile(patientUserId);

        // Read the doctor ID before acquiring locks.
        Appointment existing = appointmentRepository
                .findByIdAndPatientProfileId(
                        appointmentId,
                        patientProfile.getId()
                )
                .orElseThrow(AppointmentNotFoundException::new);

        // Always acquire locks in this order: doctor, then appointment.
        doctorBookingLockService.lockDoctorForBooking(
                existing.getDoctorProfileId()
        );

        Appointment appointment = appointmentRepository
                .findByIdAndPatientProfileIdForUpdate(
                        appointmentId,
                        patientProfile.getId()
                )
                .orElseThrow(AppointmentNotFoundException::new);

        validateScheduledAppointment(appointment, true);
        validateCancellationCutoff(appointment);

        AppointmentStatus previousStatus = appointment.getStatus();
        OffsetDateTime now = OffsetDateTime.now(clinicZoneId);
        String normalizedReason = normalizeReason(reason);

        appointment.cancel(
                patientUserId,
                normalizedReason,
                now
        );

        Appointment saved = appointmentRepository.saveAndFlush(appointment);
        appointmentAuditService.recordEvent(
                saved.getId(),
                patientUserId,
                AppointmentAuditEventType.CANCELLED,
                previousStatus,
                saved.getStatus(),
                normalizedReason,
                null,
                now
        );

        return new AppointmentCancellationResponse(
                saved.getId(),
                saved.getStatus(),
                saved.getCancellationReason(),
                saved.getCancelledAt()
        );
    }


    @Transactional
	public AppointmentResponse rescheduleAppointment(
			UUID patientUserId,
			UUID appointmentId,
			AppointmentRescheduleRequest request
	) {
		PatientProfile patientProfile = getPatientProfile(patientUserId);

		Appointment existing = appointmentRepository
				.findByIdAndPatientProfileId(
						appointmentId,
						patientProfile.getId()
				)
				.orElseThrow(AppointmentNotFoundException::new);

		// Rescheduling is restricted to the existing doctor.
		UUID doctorProfileId = existing.getDoctorProfileId();

		doctorBookingLockService.lockDoctorForBooking(doctorProfileId);

		Appointment oldAppointment = appointmentRepository
				.findByIdAndPatientProfileIdForUpdate(
						appointmentId,
						patientProfile.getId()
				)
				.orElseThrow(AppointmentNotFoundException::new);

		validateScheduledAppointment(oldAppointment, true);
		validateCancellationCutoff(oldAppointment);

		// Capture status before changing it.
		AppointmentStatus previousStatus = oldAppointment.getStatus();

		OffsetDateTime now = OffsetDateTime.now(clinicZoneId);

		// Mark the old appointment cancelled before inserting the replacement.
		oldAppointment.markAsRescheduled(
				null,
				patientUserId,
				now
		);

		appointmentRepository.saveAndFlush(oldAppointment);

		// Reuse the existing booking flow.
		AppointmentBookingRequest bookingRequest =
				new AppointmentBookingRequest(
						doctorProfileId,
						request.newStartAt(),
						oldAppointment.getReasonForVisit(),
						oldAppointment.getPatientNotes()
				);

		AppointmentResponse newAppointment =
				appointmentBookingService.bookAppointment(
						patientUserId,
						bookingRequest
				);

		// Link the original appointment to its replacement.
		oldAppointment.setRescheduledToAppointmentId(
				newAppointment.id()
		);

		appointmentRepository.saveAndFlush(oldAppointment);

		// Record the rescheduling event.
		appointmentAuditService.recordEvent(
				oldAppointment.getId(),
				patientUserId,
				AppointmentAuditEventType.RESCHEDULED,
				previousStatus,
				AppointmentStatus.CANCELLED,
				"Appointment rescheduled",
				newAppointment.id(),
				OffsetDateTime.now(clinicZoneId)
		);

		return newAppointment;
	}

    private PatientProfile getPatientProfile(UUID patientUserId) {
        return patientProfileRepository.findByUserId(patientUserId)
                .orElseThrow(PatientProfileRequiredException::new);
    }

    private void validateScheduledAppointment(
            Appointment appointment,
            boolean rescheduling
    ) {
        if (appointment.getStatus() != AppointmentStatus.SCHEDULED) {
            String message = "Only scheduled appointments can be modified";

            if (rescheduling) {
                throw new AppointmentReschedulingNotAllowedException(message);
            }

            throw new AppointmentCancellationNotAllowedException(message);
        }
    }

    private void validateCancellationCutoff(Appointment appointment) {
        OffsetDateTime now = OffsetDateTime.now(clinicZoneId);

        OffsetDateTime cutoffTime = appointment.getStartAt()
                .minusMinutes(cancellationCutoffMinutes);

        if (!now.isBefore(cutoffTime)) {
            throw new AppointmentCancellationNotAllowedException(
                    "Cancellation and rescheduling must be completed at least "
                            + cancellationCutoffMinutes
                            + " minutes before the appointment"
            );
        }
    }
    private String normalizeReason(String reason) {
        if (reason == null || reason.isBlank()) {
            return null;
        }

        return reason.trim();
    }
}
