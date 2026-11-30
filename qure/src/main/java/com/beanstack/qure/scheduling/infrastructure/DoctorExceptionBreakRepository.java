package com.beanstack.qure.scheduling.infrastructure;

import com.beanstack.qure.scheduling.domain.DoctorExceptionBreak;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DoctorExceptionBreakRepository
        extends JpaRepository<DoctorExceptionBreak, UUID> {

    List<DoctorExceptionBreak>
    findAllByExceptionSessionIdOrderByStartTimeAsc(UUID exceptionSessionId);

    void deleteAllByExceptionSessionId(UUID exceptionSessionId);
}