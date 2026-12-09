
package com.beanstack.qure.consultation.infrastructure;

import com.beanstack.qure.consultation.domain.Consultation;
import com.beanstack.qure.consultation.domain.ConsultationStatus;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface ConsultationRepository
        extends JpaRepository<Consultation, UUID> {

    boolean existsByAppointmentId(UUID appointmentId);

    Optional<Consultation> findByAppointmentId(UUID appointmentId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT c
        FROM Consultation c
        WHERE c.appointmentId = :appointmentId
    """)
    Optional<Consultation> findByAppointmentIdForUpdate(
            @Param("appointmentId") UUID appointmentId
    );

    Page<Consultation> findByPatientProfileIdOrderByStartedAtDesc(
            UUID patientProfileId,
            Pageable pageable
    );

    Page<Consultation> findByDoctorProfileIdOrderByStartedAtDesc(
            UUID doctorProfileId,
            Pageable pageable
    );
    @Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
		SELECT c
		FROM Consultation c
		WHERE c.id = :consultationId
	""")
	Optional<Consultation> findByIdForUpdate(
			@Param("consultationId") UUID consultationId
	);


	Page<Consultation> findByPatientProfileIdAndStatusOrderByStartedAtDesc(
			UUID patientProfileId,
			ConsultationStatus status,
			Pageable pageable
	);

	Optional<Consultation> findByIdAndPatientProfileIdAndStatus(
			UUID consultationId,
			UUID patientProfileId,
			ConsultationStatus status
	);

	
}
