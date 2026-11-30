package com.beanstack.qure.doctor.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.beanstack.qure.doctor.domain.DoctorProfile;
import com.beanstack.qure.doctor.domain.DoctorProfileStatus;
import com.beanstack.qure.identity.domain.Role;

import jakarta.persistence.LockModeType;

public interface DoctorProfileRepository
        extends JpaRepository<DoctorProfile, UUID> {

    Optional<DoctorProfile> findByUserId(UUID userId);

    boolean existsByUserId(UUID userId);

    List<DoctorProfile> findAllByProfileStatus(
            DoctorProfileStatus profileStatus
    );

   @Query(
		value = """
			SELECT dp
			FROM DoctorProfile dp
			WHERE dp.profileStatus = :status
			AND EXISTS (
				SELECT u.id
				FROM User u
				WHERE u.id = dp.userId
					AND u.role = :role
					AND u.active = true
					AND u.emailVerified = true
			)
			AND (
				CAST(:specialization AS String) IS NULL
				OR LOWER(dp.specialization) LIKE LOWER(CONCAT('%', CAST(:specialization AS String), '%'))
			)
			AND (
				CAST(:department AS String) IS NULL
				OR LOWER(dp.department) LIKE LOWER(CONCAT('%', CAST(:department AS String), '%'))
			)
			AND (
				CAST(:search AS String) IS NULL
				OR LOWER(dp.displayName) LIKE LOWER(CONCAT('%', CAST(:search AS String), '%'))
				OR LOWER(dp.specialization) LIKE LOWER(CONCAT('%', CAST(:search AS String), '%'))
				OR LOWER(COALESCE(dp.department, '')) LIKE LOWER(CONCAT('%', CAST(:search AS String), '%'))
			)
			""",
		countQuery = """
			SELECT COUNT(dp)
			FROM DoctorProfile dp
			WHERE dp.profileStatus = :status
			AND EXISTS (
				SELECT u.id
				FROM User u
				WHERE u.id = dp.userId
					AND u.role = :role
					AND u.active = true
					AND u.emailVerified = true
			)
			AND (
				CAST(:specialization AS String) IS NULL
				OR LOWER(dp.specialization) LIKE LOWER(CONCAT('%', CAST(:specialization AS String), '%'))
			)
			AND (
				CAST(:department AS String) IS NULL
				OR LOWER(dp.department) LIKE LOWER(CONCAT('%', CAST(:department AS String), '%'))
			)
			AND (
				CAST(:search AS String) IS NULL
				OR LOWER(dp.displayName) LIKE LOWER(CONCAT('%', CAST(:search AS String), '%'))
				OR LOWER(dp.specialization) LIKE LOWER(CONCAT('%', CAST(:search AS String), '%'))
				OR LOWER(COALESCE(dp.department, '')) LIKE LOWER(CONCAT('%', CAST(:search AS String), '%'))
			)
			"""
	)
	Page<DoctorProfile> findVisibleDoctors(
			@Param("status") DoctorProfileStatus status,
			@Param("role") Role role,
			@Param("specialization") String specialization,
			@Param("department") String department,
			@Param("search") String search,
			Pageable pageable
	);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
		SELECT dp
		FROM DoctorProfile dp
		WHERE dp.userId = :userId
	""")
	Optional<DoctorProfile> findByUserIdForUpdate(@Param("userId") UUID userId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
		SELECT dp
		FROM DoctorProfile dp
		WHERE dp.id = :doctorProfileId
	""")
	Optional<DoctorProfile> findByIdForUpdate(
			@Param("doctorProfileId") UUID doctorProfileId
	);
}