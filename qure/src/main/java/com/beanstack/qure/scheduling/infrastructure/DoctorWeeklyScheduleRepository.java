package com.beanstack.qure.scheduling.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.beanstack.qure.scheduling.domain.DoctorWeeklySchedule;

public interface DoctorWeeklyScheduleRepository
        extends JpaRepository<DoctorWeeklySchedule, UUID> {

    List<DoctorWeeklySchedule>
    findAllByDoctorProfileIdAndActiveTrueOrderByDayOfWeekAscStartTimeAsc(
            UUID doctorProfileId
    );

    List<DoctorWeeklySchedule>
    findAllByDoctorProfileIdOrderByDayOfWeekAscStartTimeAsc(
            UUID doctorProfileId
    );

    Optional<DoctorWeeklySchedule>
    findByIdAndDoctorProfileId(UUID id, UUID doctorProfileId);

    List<DoctorWeeklySchedule>
    findAllByDoctorProfileIdAndDayOfWeekAndActiveTrue(
            UUID doctorProfileId,
            java.time.DayOfWeek dayOfWeek
    );
}