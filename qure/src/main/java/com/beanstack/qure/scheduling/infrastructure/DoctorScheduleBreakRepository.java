package com.beanstack.qure.scheduling.infrastructure;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.beanstack.qure.scheduling.domain.DoctorScheduleBreak;

public interface DoctorScheduleBreakRepository
        extends JpaRepository<DoctorScheduleBreak, UUID> {

    List<DoctorScheduleBreak>
    findAllByWeeklyScheduleIdOrderByStartTimeAsc(UUID weeklyScheduleId);

    void deleteAllByWeeklyScheduleId(UUID weeklyScheduleId);
}