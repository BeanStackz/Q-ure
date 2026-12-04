package com.beanstack.qure.queue.infrastructure;

import com.beanstack.qure.queue.domain.DoctorQueueEntry;
import com.beanstack.qure.queue.domain.QueueEntryStatus;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DoctorQueueEntryRepository
        extends JpaRepository<DoctorQueueEntry, UUID> {

    Optional<DoctorQueueEntry> findByAppointmentId(
            UUID appointmentId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT e
        FROM DoctorQueueEntry e
        WHERE e.appointmentId = :appointmentId
    """)
    Optional<DoctorQueueEntry> findByAppointmentIdForUpdate(
            @Param("appointmentId") UUID appointmentId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT e
        FROM DoctorQueueEntry e
        WHERE e.id = :entryId
    """)
    Optional<DoctorQueueEntry> findByIdForUpdate(
            @Param("entryId") UUID entryId
    );

    List<DoctorQueueEntry> findAllByDailyQueueIdOrderByQueueNumberAsc(
            UUID dailyQueueId
    );

    Page<DoctorQueueEntry> findAllByDailyQueueIdOrderByQueueNumberAsc(
            UUID dailyQueueId,
            Pageable pageable
    );

    List<DoctorQueueEntry> findAllByDailyQueueIdAndStatusOrderByQueueNumberAsc(
            UUID dailyQueueId,
            QueueEntryStatus status
    );

    Optional<DoctorQueueEntry>
    findFirstByDailyQueueIdAndStatusOrderByQueueNumberAsc(
            UUID dailyQueueId,
            QueueEntryStatus status
    );

  
	@Query("""
		SELECT COUNT(e) FROM DoctorQueueEntry e
		WHERE e.dailyQueueId = :dailyQueueId
		AND e.status = :status
		""")
	long countByDailyQueueIdAndStatus(
			@Param("dailyQueueId") UUID dailyQueueId,
			@Param("status") QueueEntryStatus status
	);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
		SELECT e FROM DoctorQueueEntry e
		WHERE e.dailyQueueId = :dailyQueueId
		AND e.status = :status
		ORDER BY e.queueNumber ASC
		""")
	List<DoctorQueueEntry> findWaitingEntriesForUpdate(
			@Param("dailyQueueId") UUID dailyQueueId,
			@Param("status") QueueEntryStatus status
	);

        long countByDailyQueueIdAndQueueNumberLessThanAndStatusIn(
                UUID dailyQueueId,
                Integer queueNumber,
                List<QueueEntryStatus> statuses
        );

        

}