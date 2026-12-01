package com.beanstack.qure.queue.application;

import com.beanstack.qure.appointment.domain.Appointment;
import com.beanstack.qure.appointment.infrastructure.AppointmentRepository;
import com.beanstack.qure.doctor.domain.DoctorProfile;
import com.beanstack.qure.doctor.domain.DoctorProfileStatus;
import com.beanstack.qure.doctor.infrastructure.DoctorProfileRepository;
import com.beanstack.qure.patient.domain.PatientProfile;
import com.beanstack.qure.patient.infrastructure.PatientProfileRepository;
import com.beanstack.qure.queue.api.dto.DoctorDailyQueueResponse;
import com.beanstack.qure.queue.api.dto.DoctorQueueEntryResponse;
import com.beanstack.qure.queue.api.dto.DoctorQueueStatisticsResponse;
import com.beanstack.qure.queue.domain.DoctorDailyQueue;
import com.beanstack.qure.queue.domain.DoctorQueueEntry;
import com.beanstack.qure.queue.domain.QueueEntryStatus;
import com.beanstack.qure.queue.infrastructure.DoctorDailyQueueRepository;
import com.beanstack.qure.queue.infrastructure.DoctorQueueEntryRepository;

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
public class DoctorQueueQueryService {

    private final DoctorDailyQueueRepository dailyQueueRepository;
    private final DoctorQueueEntryRepository queueEntryRepository;
    private final DoctorProfileRepository doctorProfileRepository;
    private final AppointmentRepository appointmentRepository;
    private final PatientProfileRepository patientProfileRepository;
    private final ZoneId clinicZoneId;

    public DoctorQueueQueryService(
            DoctorDailyQueueRepository dailyQueueRepository,
            DoctorQueueEntryRepository queueEntryRepository,
            DoctorProfileRepository doctorProfileRepository,
            AppointmentRepository appointmentRepository,
            PatientProfileRepository patientProfileRepository,
            ZoneId clinicZoneId
    ) {
        this.dailyQueueRepository = dailyQueueRepository;
        this.queueEntryRepository = queueEntryRepository;
        this.doctorProfileRepository = doctorProfileRepository;
        this.appointmentRepository = appointmentRepository;
        this.patientProfileRepository = patientProfileRepository;
        this.clinicZoneId = clinicZoneId;
    }

    @Transactional(readOnly = true)
    public DoctorDailyQueueResponse getTodayQueue(UUID doctorUserId) {
        return getQueueByDate(
                doctorUserId,
                LocalDate.now(clinicZoneId)
        );
    }

    @Transactional(readOnly = true)
    public DoctorDailyQueueResponse getQueueByDate(
            UUID doctorUserId,
            LocalDate date
    ) {
        DoctorProfile doctorProfile = getApprovedDoctor(doctorUserId);

        DoctorDailyQueue queue = dailyQueueRepository
                .findByDoctorProfileIdAndQueueDate(
                        doctorProfile.getId(),
                        date
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No queue found for the requested date"
                ));

        List<DoctorQueueEntry> entries =
                queueEntryRepository
                        .findAllByDailyQueueIdOrderByQueueNumberAsc(
                                queue.getId()
                        );

        return toQueueResponse(queue, entries);
    }

    @Transactional(readOnly = true)
    public List<DoctorQueueEntryResponse> getWaitingPatients(
            UUID doctorUserId
    ) {
        DoctorProfile doctorProfile = getApprovedDoctor(doctorUserId);

        DoctorDailyQueue queue = getTodayDailyQueue(doctorProfile.getId());

        return queueEntryRepository
                .findAllByDailyQueueIdAndStatusOrderByQueueNumberAsc(
                        queue.getId(),
                        QueueEntryStatus.WAITING
                )
                .stream()
                .map(this::toEntryResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public DoctorQueueEntryResponse getCurrentPatient(
            UUID doctorUserId
    ) {
        DoctorProfile doctorProfile = getApprovedDoctor(doctorUserId);

        DoctorDailyQueue queue = getTodayDailyQueue(doctorProfile.getId());

        DoctorQueueEntry entry = queueEntryRepository
                .findFirstByDailyQueueIdAndStatusOrderByQueueNumberAsc(
                        queue.getId(),
                        QueueEntryStatus.IN_CONSULTATION
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No patient is currently in consultation"
                ));

        return toEntryResponse(entry);
    }

    @Transactional(readOnly = true)
    public DoctorQueueStatisticsResponse getTodayStatistics(
            UUID doctorUserId
    ) {
        DoctorProfile doctorProfile = getApprovedDoctor(doctorUserId);

        DoctorDailyQueue queue = getTodayDailyQueue(doctorProfile.getId());

        return toStatistics(queue.getId());
    }

    @Transactional(readOnly = true)
    public DoctorQueueEntryResponse getQueueEntry(
            UUID doctorUserId,
            UUID entryId
    ) {
        DoctorProfile doctorProfile = getApprovedDoctor(doctorUserId);

        DoctorQueueEntry entry = queueEntryRepository
                .findById(entryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Queue entry not found"
                ));

        // Verify that the entry belongs to this doctor's queue.
        dailyQueueRepository.findByIdAndDoctorProfileId(
                entry.getDailyQueueId(),
                doctorProfile.getId()
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Queue entry not found"
        ));

        return toEntryResponse(entry);
    }

    private DoctorProfile getApprovedDoctor(UUID doctorUserId) {
        DoctorProfile doctorProfile = doctorProfileRepository
                .findByUserId(doctorUserId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Doctor profile not found"
                ));

        if (doctorProfile.getProfileStatus() != DoctorProfileStatus.APPROVED) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Doctor profile is not approved"
            );
        }

        return doctorProfile;
    }

    private DoctorDailyQueue getTodayDailyQueue(UUID doctorProfileId) {
        LocalDate today = LocalDate.now(clinicZoneId);

        return dailyQueueRepository
                .findByDoctorProfileIdAndQueueDate(
                        doctorProfileId,
                        today
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No queue found for today"
                ));
    }

    private DoctorDailyQueueResponse toQueueResponse(
            DoctorDailyQueue queue,
            List<DoctorQueueEntry> entries
    ) {
        return new DoctorDailyQueueResponse(
                queue.getId(),
                queue.getDoctorProfileId(),
                queue.getQueueDate(),
                queue.getStatus(),
                queue.getLastQueueNumber(),
                toStatistics(queue.getId()),
                entries.stream()
                        .map(this::toEntryResponse)
                        .toList()
        );
    }

    private DoctorQueueStatisticsResponse toStatistics(UUID queueId) {
        long waiting = count(queueId, QueueEntryStatus.WAITING);
        long inConsultation = count(
                queueId,
                QueueEntryStatus.IN_CONSULTATION
        );
        long completed = count(queueId, QueueEntryStatus.COMPLETED);
        long skipped = count(queueId, QueueEntryStatus.SKIPPED);
        long noShow = count(queueId, QueueEntryStatus.NO_SHOW);

        return new DoctorQueueStatisticsResponse(
                waiting + inConsultation + completed + skipped + noShow,
                waiting,
                inConsultation,
                completed,
                skipped,
                noShow
        );
    }

    private long count(UUID queueId, QueueEntryStatus status) {
        return queueEntryRepository.countByDailyQueueIdAndStatus(
                queueId,
                status
        );
    }

    private DoctorQueueEntryResponse toEntryResponse(
            DoctorQueueEntry entry
    ) {
        Appointment appointment = appointmentRepository
                .findById(entry.getAppointmentId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Appointment not found"
                ));

        PatientProfile patient = patientProfileRepository
                .findById(appointment.getPatientProfileId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Patient profile not found"
                ));

        String patientName = (
                patient.getFirstName() + " " + patient.getLastName()
        ).trim();

        return new DoctorQueueEntryResponse(
                entry.getId(),
                entry.getAppointmentId(),
                entry.getQueueNumber(),
                entry.getStatus(),
                patientName,
                patient.getPhoneNumber(),
                appointment.getStartAt(),
                appointment.getEndAt(),
                appointment.getReasonForVisit(),
                entry.getCheckedInAt(),
                entry.getCalledAt(),
                entry.getCompletedAt()
        );
    }
}