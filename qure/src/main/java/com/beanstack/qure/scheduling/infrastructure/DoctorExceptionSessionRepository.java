package com.beanstack.qure.scheduling.infrastructure;

import com.beanstack.qure.scheduling.domain.DoctorExceptionSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DoctorExceptionSessionRepository
        extends JpaRepository<DoctorExceptionSession, UUID> {

    List<DoctorExceptionSession>
    findAllByExceptionIdOrderByStartTimeAsc(UUID exceptionId);

    Optional<DoctorExceptionSession>
    findByIdAndExceptionId(
            UUID id,
            UUID exceptionId
    );

    void deleteAllByExceptionId(UUID exceptionId);
}