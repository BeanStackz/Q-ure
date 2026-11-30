package com.beanstack.qure.scheduling.infrastructure;

import com.beanstack.qure.scheduling.domain.DoctorScheduleException;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DoctorScheduleExceptionRepository
        extends JpaRepository<DoctorScheduleException, UUID> {

    List<DoctorScheduleException>
    findAllByDoctorProfileIdOrderByExceptionDateAsc(UUID doctorProfileId);

    Optional<DoctorScheduleException>
    findByDoctorProfileIdAndExceptionDate(
            UUID doctorProfileId,
            LocalDate exceptionDate
    );

    Optional<DoctorScheduleException>
    findByIdAndDoctorProfileId(
            UUID id,
            UUID doctorProfileId
    );

    List<DoctorScheduleException>
    findAllByDoctorProfileIdAndExceptionDateBetweenAndActiveTrueOrderByExceptionDateAsc(
            UUID doctorProfileId,
            LocalDate startDate,
            LocalDate endDate
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT e
            FROM DoctorScheduleException e
            WHERE e.id = :exceptionId
            AND e.doctorProfileId = :doctorProfileId
            """)
    Optional<DoctorScheduleException> findByIdAndDoctorProfileIdForUpdate(
            @Param("exceptionId") UUID exceptionId,
            @Param("doctorProfileId") UUID doctorProfileId
    );
}