package com.beanstack.qure.queue.infrastructure;

import com.beanstack.qure.queue.domain.DoctorDailyQueue;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

public interface DoctorDailyQueueRepository
        extends JpaRepository<DoctorDailyQueue, UUID> {

    Optional<DoctorDailyQueue> findByDoctorProfileIdAndQueueDate(
            UUID doctorProfileId,
            LocalDate queueDate
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT q
        FROM DoctorDailyQueue q
        WHERE q.id = :queueId
    """)
    Optional<DoctorDailyQueue> findByIdForUpdate(
            @Param("queueId") UUID queueId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT q
        FROM DoctorDailyQueue q
        WHERE q.doctorProfileId = :doctorProfileId
        AND q.queueDate = :queueDate
    """)
    Optional<DoctorDailyQueue> findByDoctorAndDateForUpdate(
            @Param("doctorProfileId") UUID doctorProfileId,
            @Param("queueDate") LocalDate queueDate
    );

    @Modifying
    @Query(value = """
        INSERT INTO doctor_daily_queues (
            id,
            doctor_profile_id,
            queue_date,
            last_queue_number,
            status,
            created_at,
            updated_at
        )
        VALUES (
            :id,
            :doctorProfileId,
            :queueDate,
            0,
            'OPEN',
            :now,
            :now
        )
        ON CONFLICT (doctor_profile_id, queue_date)
        DO NOTHING
        """, nativeQuery = true)
    int createDailyQueueIfAbsent(
            @Param("id") UUID id,
            @Param("doctorProfileId") UUID doctorProfileId,
            @Param("queueDate") LocalDate queueDate,
            @Param("now") OffsetDateTime now
    );

    Optional<DoctorDailyQueue> findByIdAndDoctorProfileId(
            UUID queueId,
            UUID doctorProfileId
    );
    
}