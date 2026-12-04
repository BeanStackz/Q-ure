package com.beanstack.qure.queue.application;

import com.beanstack.qure.appointment.domain.Appointment;
import com.beanstack.qure.queue.domain.DoctorDailyQueue;
import com.beanstack.qure.queue.domain.DoctorQueueEntry;
import com.beanstack.qure.queue.domain.QueueEntryStatus;
import com.beanstack.qure.queue.domain.QueueStatus;
import com.beanstack.qure.queue.infrastructure.DoctorDailyQueueRepository;
import com.beanstack.qure.queue.infrastructure.DoctorQueueEntryRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

@Service
public class QueueEntryService {

    private final DoctorDailyQueueRepository dailyQueueRepository;
    private final DoctorQueueEntryRepository queueEntryRepository;
    private final ZoneId clinicZoneId;
	private final QueueEventPublisher queueEventPublisher;

    public QueueEntryService(
            DoctorDailyQueueRepository dailyQueueRepository,
            DoctorQueueEntryRepository queueEntryRepository,
            ZoneId clinicZoneId,
			QueueEventPublisher queueEventPublisher
    ) {
        this.dailyQueueRepository = dailyQueueRepository;
        this.queueEntryRepository = queueEntryRepository;
        this.clinicZoneId = clinicZoneId;
		this.queueEventPublisher = queueEventPublisher;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public DoctorQueueEntry createEntryForCheckIn(
            Appointment appointment,
            OffsetDateTime now
    ) {

        // Prevent duplicate queue entries if this operation is retried.
        var existingEntry = queueEntryRepository
                .findByAppointmentId(appointment.getId());

        if (existingEntry.isPresent()) {
            return existingEntry.get();
        }

        UUID doctorProfileId = appointment.getDoctorProfileId();

        // Queue date is based on the appointment's clinic-local date.
        LocalDate queueDate = appointment.getStartAt()
                .atZoneSameInstant(clinicZoneId)
                .toLocalDate();

        // Create the daily queue if it does not already exist.
        dailyQueueRepository.createDailyQueueIfAbsent(
                UUID.randomUUID(),
                doctorProfileId,
                queueDate,
                now
        );

        // Lock the daily queue before allocating a number.
        DoctorDailyQueue dailyQueue = dailyQueueRepository
                .findByDoctorAndDateForUpdate(
                        doctorProfileId,
                        queueDate
                )
                .orElseThrow(() -> new IllegalStateException(
                        "Unable to create or retrieve the daily queue"
                ));
		if (dailyQueue.getStatus() != QueueStatus.OPEN) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT,
					"Today's queue is closed. Patient check-in is not allowed."
			);
		}

        // Allocate the next sequential queue number.
        int queueNumber = dailyQueue.allocateNextQueueNumber(now);

        dailyQueueRepository.save(dailyQueue);

        // Create the patient's queue entry.
        DoctorQueueEntry entry = new DoctorQueueEntry(
                dailyQueue.getId(),
                appointment.getId(),
                queueNumber,
                now
        );

        DoctorQueueEntry savedEntry = queueEntryRepository.saveAndFlush(entry);
        queueEventPublisher.publish(
                dailyQueue.getId(),
                dailyQueue.getDoctorProfileId(),
                now
        );

        return savedEntry;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void startConsultationForAppointment(
            UUID appointmentId,
            OffsetDateTime now
    ) {
        DoctorQueueEntry entry = queueEntryRepository
                .findByAppointmentIdForUpdate(appointmentId)
                .orElseThrow(() -> new IllegalStateException(
                        "Queue entry not found for checked-in appointment"
                ));

        entry.startConsultation(now);
        queueEntryRepository.saveAndFlush(entry);
        publishQueueUpdated(entry, now);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void completeConsultationForAppointment(
            UUID appointmentId,
            OffsetDateTime now
    ) {
        DoctorQueueEntry entry = queueEntryRepository
                .findByAppointmentIdForUpdate(appointmentId)
                .orElseThrow(() -> new IllegalStateException(
                        "Queue entry not found for appointment in consultation"
                ));

        entry.complete(now);
        queueEntryRepository.saveAndFlush(entry);
        publishQueueUpdated(entry, now);
    }

    @Transactional(propagation = Propagation.MANDATORY)
	public void startConsultation(UUID appointmentId, OffsetDateTime now) {

		DoctorQueueEntry entry = queueEntryRepository
				.findByAppointmentId(appointmentId)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND,
						"Queue entry not found for appointment"
				));

		// Lock the daily queue before changing an entry.
		DoctorDailyQueue dailyQueue = dailyQueueRepository
				.findByIdForUpdate(entry.getDailyQueueId())
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND,
						"Daily queue not found"
				));

		entry = queueEntryRepository.findByIdForUpdate(entry.getId())
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND,
						"Queue entry not found"
				));

		long activeConsultations =
				queueEntryRepository.countByDailyQueueIdAndStatus(
						entry.getDailyQueueId(),
						QueueEntryStatus.IN_CONSULTATION
				);

		if (activeConsultations > 0) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT,
					"Another patient is already in consultation"
			);
		}

		entry.startConsultation(now);

		queueEntryRepository.save(entry);

        queueEventPublisher.publish(
                dailyQueue.getId(),
                dailyQueue.getDoctorProfileId(),
                now
        );
	}

    @Transactional(propagation = Propagation.MANDATORY)
	public void completeConsultation(UUID appointmentId, OffsetDateTime now) {

		DoctorQueueEntry entry = queueEntryRepository
				.findByAppointmentId(appointmentId)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND,
						"Queue entry not found for appointment"
				));

		DoctorDailyQueue dailyQueue = dailyQueueRepository
				.findByIdForUpdate(entry.getDailyQueueId())
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND,
						"Daily queue not found"
				));

		entry = queueEntryRepository.findByIdForUpdate(entry.getId())
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND,
						"Queue entry not found"
				));

		entry.complete(now);

		queueEntryRepository.save(entry);
        queueEventPublisher.publish(
                dailyQueue.getId(),
                dailyQueue.getDoctorProfileId(),
                now
        );
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public void markNoShow(UUID appointmentId, OffsetDateTime now) {

		queueEntryRepository.findByAppointmentId(appointmentId)
				.ifPresent(existingEntry -> {

					DoctorDailyQueue dailyQueue =
							dailyQueueRepository.findByIdForUpdate(
							existingEntry.getDailyQueueId()
					).orElseThrow(() -> new ResponseStatusException(
							HttpStatus.NOT_FOUND,
							"Daily queue not found"
					));

					DoctorQueueEntry entry =
							queueEntryRepository.findByIdForUpdate(
									existingEntry.getId()
							).orElseThrow(() -> new ResponseStatusException(
									HttpStatus.NOT_FOUND,
									"Queue entry not found"
							));

					entry.markNoShow(now);
					queueEntryRepository.save(entry);
                    queueEventPublisher.publish(
                            dailyQueue.getId(),
                            dailyQueue.getDoctorProfileId(),
                            now
                    );
				});
	}
	@Transactional(propagation = Propagation.MANDATORY)
	public void skipPatient(UUID entryId, UUID doctorProfileId, OffsetDateTime now) {

		DoctorQueueEntry existingEntry = queueEntryRepository
				.findById(entryId)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND,
						"Queue entry not found"
				));

		DoctorDailyQueue dailyQueue = dailyQueueRepository
				.findByIdForUpdate(existingEntry.getDailyQueueId())
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND,
						"Daily queue not found"
				));

		if (!dailyQueue.getDoctorProfileId().equals(doctorProfileId)) {
			throw new ResponseStatusException(
					HttpStatus.FORBIDDEN,
					"You cannot modify another doctor's queue"
			);
		}

		DoctorQueueEntry entry = queueEntryRepository
				.findByIdForUpdate(entryId)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND,
						"Queue entry not found"
				));

		entry.skip(now);

		queueEntryRepository.save(entry);
        queueEventPublisher.publish(
                dailyQueue.getId(),
                dailyQueue.getDoctorProfileId(),
                now
        );
	}

    private void publishQueueUpdated(
            DoctorQueueEntry entry,
            OffsetDateTime now
    ) {
        DoctorDailyQueue dailyQueue = dailyQueueRepository
                .findById(entry.getDailyQueueId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Daily queue not found"
                ));

        queueEventPublisher.publish(
                dailyQueue.getId(),
                dailyQueue.getDoctorProfileId(),
                now
        );
    }

	@Transactional(propagation = Propagation.MANDATORY)
	public UUID callNextPatient(UUID doctorProfileId, LocalDate queueDate, OffsetDateTime now) {

		DoctorDailyQueue dailyQueue = dailyQueueRepository
				.findByDoctorAndDateForUpdate(doctorProfileId, queueDate)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND,
						"Daily queue not found"
				));

		if (dailyQueue.getStatus() != QueueStatus.OPEN) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT,
					"The daily queue is closed"
			);
		}

		long activeConsultations =
				queueEntryRepository.countByDailyQueueIdAndStatus(
						dailyQueue.getId(),
						QueueEntryStatus.IN_CONSULTATION
				);

		if (activeConsultations > 0) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT,
					"A patient is already in consultation"
			);
		}

		List<DoctorQueueEntry> waitingEntries =
				queueEntryRepository.findWaitingEntriesForUpdate(
						dailyQueue.getId(),
						QueueEntryStatus.WAITING
				);

		if (waitingEntries.isEmpty()) {
			throw new ResponseStatusException(
					HttpStatus.NOT_FOUND,
					"No waiting patients in the queue"
			);
		}

		DoctorQueueEntry nextEntry = waitingEntries.getFirst();

		// The appointment lifecycle service owns the appointment transition.
		return nextEntry.getAppointmentId();
	}

	@Transactional(readOnly = true)
	public UUID getNextWaitingAppointmentId(
			UUID doctorProfileId,
			LocalDate queueDate
	) {
		DoctorDailyQueue dailyQueue = dailyQueueRepository
				.findByDoctorProfileIdAndQueueDate(doctorProfileId, queueDate)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND,
						"Daily queue not found"
				));

		if (dailyQueue.getStatus() != QueueStatus.OPEN) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT,
					"The daily queue is closed"
			);
		}

		return queueEntryRepository
				.findFirstByDailyQueueIdAndStatusOrderByQueueNumberAsc(
						dailyQueue.getId(),
						QueueEntryStatus.WAITING
				)
				.map(DoctorQueueEntry::getAppointmentId)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND,
						"No waiting patients in the queue"
				));
	}
}