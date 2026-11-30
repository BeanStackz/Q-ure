package com.beanstack.qure.scheduling.application;

import com.beanstack.qure.doctor.domain.DoctorProfile;
import com.beanstack.qure.doctor.domain.DoctorProfileStatus;
import com.beanstack.qure.doctor.infrastructure.DoctorProfileRepository;
import com.beanstack.qure.identity.domain.Role;
import com.beanstack.qure.identity.domain.User;
import com.beanstack.qure.identity.infrastructure.UserRepository;
import com.beanstack.qure.scheduling.api.dto.ScheduleBreakRequest;
import com.beanstack.qure.scheduling.api.dto.ScheduleBreakResponse;
import com.beanstack.qure.scheduling.api.dto.WeeklyScheduleRequest;
import com.beanstack.qure.scheduling.api.dto.WeeklyScheduleResponse;
import com.beanstack.qure.scheduling.exception.DoctorScheduleAccessDeniedException;
import com.beanstack.qure.scheduling.exception.DoctorScheduleConflictException;
import com.beanstack.qure.scheduling.exception.DoctorScheduleNotFoundException;
import com.beanstack.qure.scheduling.exception.InvalidDoctorScheduleException;
import com.beanstack.qure.scheduling.domain.DoctorScheduleBreak;
import com.beanstack.qure.scheduling.domain.DoctorWeeklySchedule;
import com.beanstack.qure.scheduling.infrastructure.DoctorScheduleBreakRepository;
import com.beanstack.qure.scheduling.infrastructure.DoctorWeeklyScheduleRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

@Service
public class DoctorScheduleService {

    private final DoctorProfileRepository doctorProfileRepository;
    private final UserRepository userRepository;
    private final DoctorWeeklyScheduleRepository weeklyScheduleRepository;
    private final DoctorScheduleBreakRepository scheduleBreakRepository;

    public DoctorScheduleService(
            DoctorProfileRepository doctorProfileRepository,
            UserRepository userRepository,
            DoctorWeeklyScheduleRepository weeklyScheduleRepository,
            DoctorScheduleBreakRepository scheduleBreakRepository
    ) {
        this.doctorProfileRepository = doctorProfileRepository;
        this.userRepository = userRepository;
        this.weeklyScheduleRepository = weeklyScheduleRepository;
        this.scheduleBreakRepository = scheduleBreakRepository;
    }

    @Transactional
    public WeeklyScheduleResponse createSchedule(
            UUID userId,
            WeeklyScheduleRequest request
    ) {
        DoctorProfile doctorProfile = getApprovedDoctorProfileForUpdate(userId);

        validateScheduleRequest(request);
        validateScheduleOverlap(
                doctorProfile.getId(),
                request.dayOfWeek(),
                request.startTime(),
                request.endTime(),
                null
        );

        DoctorWeeklySchedule schedule = new DoctorWeeklySchedule(
                doctorProfile.getId(),
                request.dayOfWeek(),
                request.startTime(),
                request.endTime(),
                request.slotDurationMinutes(),
                request.bufferMinutes()
        );

        schedule = weeklyScheduleRepository.save(schedule);

        List<DoctorScheduleBreak> breaks = createBreakEntities(
                schedule.getId(),
                request.breaks()
        );

        scheduleBreakRepository.saveAll(breaks);

        return mapToResponse(schedule, breaks);
    }

    @Transactional
    public WeeklyScheduleResponse updateSchedule(
            UUID userId,
            UUID scheduleId,
            WeeklyScheduleRequest request
    ) {
        DoctorProfile doctorProfile = getApprovedDoctorProfileForUpdate(userId);

        DoctorWeeklySchedule schedule = weeklyScheduleRepository
                .findByIdAndDoctorProfileId(scheduleId, doctorProfile.getId())
                .orElseThrow(() -> new DoctorScheduleNotFoundException(
                        "Schedule not found"
                ));

        if (!schedule.isActive()) {
            throw new InvalidDoctorScheduleException(
                    "An inactive schedule cannot be updated"
            );
        }

        validateScheduleRequest(request);

        validateScheduleOverlap(
                doctorProfile.getId(),
                request.dayOfWeek(),
                request.startTime(),
                request.endTime(),
                scheduleId
        );

        schedule.updateSchedule(
                request.dayOfWeek(),
                request.startTime(),
                request.endTime(),
                request.slotDurationMinutes(),
                request.bufferMinutes()
        );

        weeklyScheduleRepository.save(schedule);

        // Replace all existing breaks as part of the same transaction.
        scheduleBreakRepository.deleteAllByWeeklyScheduleId(scheduleId);

        List<DoctorScheduleBreak> breaks = createBreakEntities(
                scheduleId,
                request.breaks()
        );

        scheduleBreakRepository.saveAll(breaks);

        return mapToResponse(schedule, breaks);
    }

    @Transactional
    public void deactivateSchedule(UUID userId, UUID scheduleId) {
        DoctorProfile doctorProfile = getApprovedDoctorProfileForUpdate(userId);

        DoctorWeeklySchedule schedule = weeklyScheduleRepository
                .findByIdAndDoctorProfileId(scheduleId, doctorProfile.getId())
                .orElseThrow(() -> new DoctorScheduleNotFoundException(
                        "Schedule not found"
                ));

        schedule.deactivate();
        weeklyScheduleRepository.save(schedule);
    }

    @Transactional(readOnly = true)
    public List<WeeklyScheduleResponse> getSchedules(UUID userId) {
        DoctorProfile doctorProfile = getDoctorProfile(userId);

        List<DoctorWeeklySchedule> schedules =
                weeklyScheduleRepository
                        .findAllByDoctorProfileIdOrderByDayOfWeekAscStartTimeAsc(
                                doctorProfile.getId()
                        );

        return schedules.stream()
                .map(schedule -> {
                    List<DoctorScheduleBreak> breaks =
                            scheduleBreakRepository
                                    .findAllByWeeklyScheduleIdOrderByStartTimeAsc(
                                            schedule.getId()
                                    );

                    return mapToResponse(schedule, breaks);
                })
                .toList();
    }

    private DoctorProfile getApprovedDoctorProfileForUpdate(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new DoctorScheduleAccessDeniedException(
                        "Doctor account not found"
                ));

        if (user.getRole() != Role.DOCTOR
                || !user.isActive()
                || !user.isEmailVerified()) {
            throw new DoctorScheduleAccessDeniedException(
                    "Doctor account is inactive, unverified, or invalid"
            );
        }

        DoctorProfile doctorProfile = doctorProfileRepository
                .findByUserIdForUpdate(userId)
                .orElseThrow(() -> new DoctorScheduleAccessDeniedException(
                        "Doctor profile not found"
                ));

        if (doctorProfile.getProfileStatus() != DoctorProfileStatus.APPROVED) {
            throw new DoctorScheduleAccessDeniedException(
                    "Your doctor profile must be approved before managing availability"
            );
        }

        return doctorProfile;
    }

    private DoctorProfile getDoctorProfile(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new DoctorScheduleAccessDeniedException(
                        "Doctor account not found"
                ));

        if (user.getRole() != Role.DOCTOR
                || !user.isActive()
                || !user.isEmailVerified()) {
            throw new DoctorScheduleAccessDeniedException(
                    "Doctor account is inactive, unverified, or invalid"
            );
        }

        return doctorProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new DoctorScheduleAccessDeniedException(
                        "Doctor profile not found"
                ));
    }

    private void validateScheduleRequest(WeeklyScheduleRequest request) {
        if (request.startTime() == null || request.endTime() == null
                || !request.startTime().isBefore(request.endTime())) {
            throw new InvalidDoctorScheduleException(
                    "Schedule start time must be before end time"
            );
        }

        if (request.breaks() == null) {
            throw new InvalidDoctorScheduleException(
                    "Breaks must be provided; use an empty list if there are none"
            );
        }

        validateBreaks(
                request.startTime(),
                request.endTime(),
                request.breaks()
        );
    }

    private void validateBreaks(
            LocalTime sessionStart,
            LocalTime sessionEnd,
            List<ScheduleBreakRequest> breaks
    ) {
        for (ScheduleBreakRequest scheduleBreak : breaks) {
            if (scheduleBreak.startTime() == null
                    || scheduleBreak.endTime() == null
                    || !scheduleBreak.startTime().isBefore(scheduleBreak.endTime())) {
                throw new InvalidDoctorScheduleException(
                        "Break start time must be before break end time"
                );
            }

            if (scheduleBreak.startTime().isBefore(sessionStart)
                    || scheduleBreak.endTime().isAfter(sessionEnd)) {
                throw new InvalidDoctorScheduleException(
                        "Break must be completely inside the working session"
                );
            }
        }

        List<ScheduleBreakRequest> sortedBreaks = breaks.stream()
                .sorted((a, b) -> a.startTime().compareTo(b.startTime()))
                .toList();

        for (int i = 1; i < sortedBreaks.size(); i++) {
            ScheduleBreakRequest previous = sortedBreaks.get(i - 1);
            ScheduleBreakRequest current = sortedBreaks.get(i);

            if (current.startTime().isBefore(previous.endTime())) {
                throw new DoctorScheduleConflictException(
                        "Schedule breaks cannot overlap"
                );
            }
        }
    }

    private void validateScheduleOverlap(
            UUID doctorProfileId,
            DayOfWeek dayOfWeek,
            LocalTime startTime,
            LocalTime endTime,
            UUID excludedScheduleId
    ) {
        List<DoctorWeeklySchedule> existingSchedules =
                weeklyScheduleRepository
                        .findAllByDoctorProfileIdAndDayOfWeekAndActiveTrue(
                                doctorProfileId,
                                dayOfWeek
                        );

        for (DoctorWeeklySchedule existing : existingSchedules) {
            if (existing.getId().equals(excludedScheduleId)) {
                continue;
            }

            boolean overlaps = startTime.isBefore(existing.getEndTime())
                    && existing.getStartTime().isBefore(endTime);

            if (overlaps) {
                throw new DoctorScheduleConflictException(
                        "This working session overlaps with another active session"
                );
            }
        }
    }

    private List<DoctorScheduleBreak> createBreakEntities(
            UUID scheduleId,
            List<ScheduleBreakRequest> requests
    ) {
        return requests.stream()
                .map(request -> new DoctorScheduleBreak(
                        scheduleId,
                        request.startTime(),
                        request.endTime()
                ))
                .toList();
    }

    private WeeklyScheduleResponse mapToResponse(
            DoctorWeeklySchedule schedule,
            List<DoctorScheduleBreak> breaks
    ) {
        List<ScheduleBreakResponse> breakResponses = breaks.stream()
                .map(scheduleBreak -> new ScheduleBreakResponse(
                        scheduleBreak.getId(),
                        scheduleBreak.getStartTime(),
                        scheduleBreak.getEndTime()
                ))
                .toList();

        return new WeeklyScheduleResponse(
                schedule.getId(),
                schedule.getDayOfWeek(),
                schedule.getStartTime(),
                schedule.getEndTime(),
                schedule.getSlotDurationMinutes(),
                schedule.getBufferMinutes(),
                schedule.isActive(),
                breakResponses,
                schedule.getCreatedAt(),
                schedule.getUpdatedAt()
        );
    }
}