package com.beanstack.qure.patient.infrastructure;

import com.beanstack.qure.patient.domain.PatientHistoryAccessGrant;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PatientHistoryAccessGrantRepository
        extends JpaRepository<PatientHistoryAccessGrant, UUID> {

    List<PatientHistoryAccessGrant>
    findByPatientProfileIdOrderByGrantedAtDesc(
            UUID patientProfileId
    );

    Optional<PatientHistoryAccessGrant>
    findByIdAndPatientProfileId(
            UUID id,
            UUID patientProfileId
    );

    Optional<PatientHistoryAccessGrant>
    findByPatientProfileIdAndDoctorProfileIdAndRevokedAtIsNull(
            UUID patientProfileId,
            UUID doctorProfileId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT g
        FROM PatientHistoryAccessGrant g
        WHERE g.id = :grantId
          AND g.patientProfileId = :patientProfileId
    """)
    Optional<PatientHistoryAccessGrant> findByIdAndPatientProfileIdForUpdate(
            @Param("grantId") UUID grantId,
            @Param("patientProfileId") UUID patientProfileId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
		SELECT g
		FROM PatientHistoryAccessGrant g
		WHERE g.patientProfileId = :patientProfileId
		AND g.doctorProfileId = :doctorProfileId
		AND g.revokedAt IS NULL
	""")
	Optional<PatientHistoryAccessGrant>
	findActiveGrantForUpdate(
			@Param("patientProfileId") UUID patientProfileId,
			@Param("doctorProfileId") UUID doctorProfileId
	);
}