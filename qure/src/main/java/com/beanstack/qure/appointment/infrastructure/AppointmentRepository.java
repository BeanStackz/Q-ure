package com.beanstack.qure.appointment.infrastructure;

import com.beanstack.qure.appointment.domain.Appointment;
import com.beanstack.qure.appointment.domain.AppointmentStatus;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AppointmentRepository
        extends JpaRepository<Appointment, UUID> {



    Optional<Appointment> findByIdAndPatientProfileId(
            UUID appointmentId,
            UUID patientProfileId
    );

    boolean existsByDoctorProfileIdAndStatusInAndStartAtLessThanAndEndAtGreaterThan(
            UUID doctorProfileId,
            List<AppointmentStatus> statuses,
            OffsetDateTime requestedEnd,
            OffsetDateTime requestedStart
    );

    Page<Appointment> findAllByPatientProfileIdOrderByStartAtDesc(
            UUID patientProfileId,
            Pageable pageable
    );

    Page<Appointment> findAllByPatientProfileIdAndStatusOrderByStartAtDesc(
            UUID patientProfileId,
            AppointmentStatus status,
            Pageable pageable
    );

    Page<Appointment> findAllByPatientProfileIdAndStartAtGreaterThanEqualOrderByStartAtAsc(
            UUID patientProfileId,
            OffsetDateTime now,
            Pageable pageable
    );

    Page<Appointment> findAllByPatientProfileIdAndStartAtLessThanOrderByStartAtDesc(
            UUID patientProfileId,
            OffsetDateTime now,
            Pageable pageable
    );


    List<Appointment> findAllByDoctorProfileIdOrderByStartAtAsc(
            UUID doctorProfileId
    );

    Optional<Appointment> findByIdAndDoctorProfileId(
            UUID appointmentId,
            UUID doctorProfileId
    );

    Page<Appointment>
	findAllByPatientProfileIdAndStatusInAndStartAtGreaterThanEqualOrderByStartAtAsc(
			UUID patientProfileId,
			List<AppointmentStatus> statuses,
			OffsetDateTime now,
			Pageable pageable
	);

	Page<Appointment>
	findAllByPatientProfileIdAndStatusAndStartAtLessThanOrderByStartAtDesc(
			UUID patientProfileId,
			AppointmentStatus status,
			OffsetDateTime now,
			Pageable pageable
	);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
		SELECT a
		FROM Appointment a
		WHERE a.id = :appointmentId
		AND a.patientProfileId = :patientProfileId
		""")
	Optional<Appointment> findByIdAndPatientProfileIdForUpdate(
			@Param("appointmentId") UUID appointmentId,
			@Param("patientProfileId") UUID patientProfileId
	);

        Page<Appointment> findAllByDoctorProfileIdOrderByStartAtAsc(
            UUID doctorProfileId,
            Pageable pageable
    );

    // Appointments for a specific doctor on a particular date.
    List<Appointment> findAllByDoctorProfileIdAndStartAtGreaterThanEqualAndStartAtLessThanOrderByStartAtAsc(
            UUID doctorProfileId,
            OffsetDateTime startAt,
            OffsetDateTime endAt
    );

    // Upcoming appointments with selected statuses.
    Page<Appointment> findAllByDoctorProfileIdAndStatusInAndStartAtGreaterThanEqualOrderByStartAtAsc(
            UUID doctorProfileId,
            List<AppointmentStatus> statuses,
            OffsetDateTime startAt,
            Pageable pageable
    );


    // Lock appointment row before changing its lifecycle status.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT a
        FROM Appointment a
        WHERE a.id = :appointmentId
          AND a.doctorProfileId = :doctorProfileId
        """)
    Optional<Appointment> findByIdAndDoctorProfileIdForUpdate(
            @Param("appointmentId") UUID appointmentId,
            @Param("doctorProfileId") UUID doctorProfileId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
			SELECT a
			FROM Appointment a
			WHERE a.status = :status
			AND a.startAt > :now
			AND a.startAt <= :horizon
			ORDER BY a.startAt ASC
			""")
	List<Appointment> findUpcomingAppointments(
			@Param("status") AppointmentStatus status,
			@Param("now") OffsetDateTime now,
			@Param("horizon") OffsetDateTime horizon
	);

   
}