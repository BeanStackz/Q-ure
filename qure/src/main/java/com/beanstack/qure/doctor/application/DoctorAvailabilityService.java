package com.beanstack.qure.doctor.application;

import com.beanstack.qure.doctor.api.dto.DoctorAvailableSlotResponse;
import com.beanstack.qure.doctor.api.dto.DoctorDailyAvailabilityResponse;
import com.beanstack.qure.doctor.exception.InvalidAvailabilityDateException;
import com.beanstack.qure.doctor.exception.DoctorProfileNotFoundException;
import com.beanstack.qure.doctor.domain.DoctorProfile;
import com.beanstack.qure.doctor.domain.DoctorProfileStatus;
import com.beanstack.qure.doctor.infrastructure.DoctorProfileRepository;
import com.beanstack.qure.identity.domain.Role;
import com.beanstack.qure.identity.domain.User;
import com.beanstack.qure.identity.infrastructure.UserRepository;
import com.beanstack.qure.scheduling.domain.*;
import com.beanstack.qure.scheduling.infrastructure.*;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class DoctorAvailabilityService {

    private final DoctorProfileRepository doctorProfileRepository;
    private final UserRepository userRepository;
    private final DoctorWeeklyScheduleRepository weeklyScheduleRepository;
    private final DoctorScheduleBreakRepository scheduleBreakRepository;
    private final DoctorScheduleExceptionRepository exceptionRepository;
    private final DoctorExceptionSessionRepository exceptionSessionRepository;
    private final DoctorExceptionBreakRepository exceptionBreakRepository;
    private final ZoneId clinicZoneId;

    public DoctorAvailabilityService(
            DoctorProfileRepository doctorProfileRepository,
            UserRepository userRepository,
            DoctorWeeklyScheduleRepository weeklyScheduleRepository,
            DoctorScheduleBreakRepository scheduleBreakRepository,
            DoctorScheduleExceptionRepository exceptionRepository,
            DoctorExceptionSessionRepository exceptionSessionRepository,
            DoctorExceptionBreakRepository exceptionBreakRepository,
            ZoneId clinicZoneId
    ) {
        this.doctorProfileRepository = doctorProfileRepository;
        this.userRepository = userRepository;
        this.weeklyScheduleRepository = weeklyScheduleRepository;
        this.scheduleBreakRepository = scheduleBreakRepository;
        this.exceptionRepository = exceptionRepository;
        this.exceptionSessionRepository = exceptionSessionRepository;
        this.exceptionBreakRepository = exceptionBreakRepository;
        this.clinicZoneId = clinicZoneId;
    }

    @Transactional(readOnly = true)
    public List<DoctorAvailableSlotResponse> getAvailableSlots(
            UUID doctorProfileId,
            LocalDate date
    ) {
        if (date == null || date.isBefore(LocalDate.now(clinicZoneId))) {
            throw new InvalidAvailabilityDateException(
                    "Availability can only be requested for today or a future date"
            );
        }

        DoctorProfile doctorProfile = doctorProfileRepository.findById(doctorProfileId)
                .orElseThrow(() -> new DoctorProfileNotFoundException(
                        "Doctor profile not found"
                ));

        User doctorUser = userRepository.findById(doctorProfile.getUserId())
                .orElseThrow(() -> new DoctorProfileNotFoundException(
                        "Doctor account not found"
                ));

        if (doctorUser.getRole() != Role.DOCTOR
                || !doctorUser.isActive()
                || !doctorUser.isEmailVerified()
                || doctorProfile.getProfileStatus() != DoctorProfileStatus.APPROVED) {
            throw new DoctorProfileNotFoundException(
                    "Doctor is not currently available for appointments"
            );
        }

        Optional<DoctorScheduleException> exception =
                exceptionRepository.findByDoctorProfileIdAndExceptionDate(
                        doctorProfileId, date
                );

        if (exception.isPresent() && exception.get().isActive()) {
            DoctorScheduleException scheduleException = exception.get();

            if (scheduleException.getExceptionType()
                    == ScheduleExceptionType.FULL_DAY_LEAVE) {
                return List.of();
            }

            return generateFromExceptionSessions(scheduleException, date);
        }

        return generateFromWeeklySchedules(doctorProfileId, date);
    }

    private List<DoctorAvailableSlotResponse> generateFromWeeklySchedules(
            UUID doctorProfileId,
            LocalDate date
    ) {
        List<DoctorWeeklySchedule> schedules =
                weeklyScheduleRepository
                        .findAllByDoctorProfileIdAndDayOfWeekAndActiveTrue(
                                doctorProfileId,
                                date.getDayOfWeek()
                        );

        List<DoctorAvailableSlotResponse> slots = new ArrayList<>();

        for (DoctorWeeklySchedule schedule : schedules) {
            List<DoctorScheduleBreak> breaks =
                    scheduleBreakRepository
                            .findAllByWeeklyScheduleIdOrderByStartTimeAsc(
                                    schedule.getId()
                            );

            List<BreakInterval> intervals = breaks.stream()
                    .map(b -> new BreakInterval(
                            b.getStartTime(),
                            b.getEndTime()
                    ))
                    .toList();

            slots.addAll(generateSessionSlots(
                    doctorProfileId,
                    date,
                    schedule.getStartTime(),
                    schedule.getEndTime(),
                    schedule.getSlotDurationMinutes(),
                    schedule.getBufferMinutes(),
                    intervals
            ));
        }

        return sortSlots(slots);
    }

    private List<DoctorAvailableSlotResponse> generateFromExceptionSessions(
            DoctorScheduleException exception,
            LocalDate date
    ) {
        List<DoctorExceptionSession> sessions =
                exceptionSessionRepository
                        .findAllByExceptionIdOrderByStartTimeAsc(exception.getId());

        List<DoctorAvailableSlotResponse> slots = new ArrayList<>();

        for (DoctorExceptionSession session : sessions) {
            List<DoctorExceptionBreak> breaks =
                    exceptionBreakRepository
                            .findAllByExceptionSessionIdOrderByStartTimeAsc(
                                    session.getId()
                            );

            List<BreakInterval> intervals = breaks.stream()
                    .map(b -> new BreakInterval(
                            b.getStartTime(),
                            b.getEndTime()
                    ))
                    .toList();

            slots.addAll(generateSessionSlots(
                    exception.getDoctorProfileId(),
                    date,
                    session.getStartTime(),
                    session.getEndTime(),
                    session.getSlotDurationMinutes(),
                    session.getBufferMinutes(),
                    intervals
            ));
        }

        return sortSlots(slots);
    }

    private List<DoctorAvailableSlotResponse> generateSessionSlots(
            UUID doctorProfileId,
            LocalDate date,
            LocalTime sessionStart,
            LocalTime sessionEnd,
            int durationMinutes,
            int bufferMinutes,
            List<BreakInterval> breaks
    ) {
        List<DoctorAvailableSlotResponse> slots = new ArrayList<>();

        List<BreakInterval> sortedBreaks = breaks.stream()
                .sorted(Comparator.comparing(BreakInterval::start))
                .toList();

        LocalTime cursor = sessionStart;

        while (true) {
            LocalTime appointmentEnd = cursor.plusMinutes(durationMinutes);
            LocalTime occupiedUntil = appointmentEnd.plusMinutes(bufferMinutes);

            // Consultation and buffer must both fit within the session.
            if (occupiedUntil.isAfter(sessionEnd)) {
                break;
            }

            BreakInterval conflictingBreak = null;

            for (BreakInterval interval : sortedBreaks) {
                if (cursor.isBefore(interval.end())
                        && occupiedUntil.isAfter(interval.start())) {
                    conflictingBreak = interval;
                    break;
                }
            }

            if (conflictingBreak != null) {
                // Resume generation after the conflicting break.
                cursor = conflictingBreak.end();
                continue;
            }

            OffsetDateTime startAt = date.atTime(cursor)
                    .atZone(clinicZoneId)
                    .toOffsetDateTime();

            OffsetDateTime endAt = date.atTime(appointmentEnd)
                    .atZone(clinicZoneId)
                    .toOffsetDateTime();

            slots.add(new DoctorAvailableSlotResponse(
                    doctorProfileId,
                    date,
                    startAt,
                    endAt,
                    durationMinutes
            ));

            cursor = occupiedUntil;
        }

        return slots;
    }

    private List<DoctorAvailableSlotResponse> sortSlots(
            List<DoctorAvailableSlotResponse> slots
    ) {
        return slots.stream()
                .sorted(Comparator.comparing(
                        DoctorAvailableSlotResponse::startAt
                ))
                .toList();
    }

    private record BreakInterval(
            LocalTime start,
            LocalTime end
    ) {
    }

    @Transactional(readOnly = true)
    public List<DoctorDailyAvailabilityResponse> getAvailabilityRange(
            UUID doctorProfileId,
            LocalDate startDate,
            LocalDate endDate
    ) {
        if (startDate == null || endDate == null) {
            throw new InvalidAvailabilityDateException(
                    "Start date and end date are required"
            );
        }

        LocalDate today = LocalDate.now(clinicZoneId);

        if (startDate.isBefore(today)) {
            throw new InvalidAvailabilityDateException(
                    "Start date cannot be in the past"
            );
        }

        if (endDate.isBefore(startDate)) {
            throw new InvalidAvailabilityDateException(
                    "End date cannot be before start date"
            );
        }

        long daysBetween = ChronoUnit.DAYS.between(startDate, endDate);

        if (daysBetween >= 31) {
            throw new InvalidAvailabilityDateException(
                    "Availability range cannot exceed 31 calendar days"
            );
        }

        List<DoctorDailyAvailabilityResponse> availability = new ArrayList<>();

        for (LocalDate date = startDate;
            !date.isAfter(endDate);
            date = date.plusDays(1)) {

            List<DoctorAvailableSlotResponse> slots =
                    getAvailableSlots(doctorProfileId, date);

            availability.add(
                    new DoctorDailyAvailabilityResponse(
                            date,
                            !slots.isEmpty(),
                            slots.size(),
                            slots
                    )
            );
        }

        return availability;
    }
}