package com.beanstack.qure.scheduling.application;

import com.beanstack.qure.doctor.domain.DoctorProfile;
import com.beanstack.qure.doctor.domain.DoctorProfileStatus;
import com.beanstack.qure.doctor.infrastructure.DoctorProfileRepository;
import com.beanstack.qure.identity.domain.Role;
import com.beanstack.qure.identity.domain.User;
import com.beanstack.qure.identity.infrastructure.UserRepository;
import com.beanstack.qure.scheduling.api.dto.ExceptionBreakRequest;
import com.beanstack.qure.scheduling.api.dto.ExceptionBreakResponse;
import com.beanstack.qure.scheduling.api.dto.ExceptionSessionRequest;
import com.beanstack.qure.scheduling.api.dto.ExceptionSessionResponse;
import com.beanstack.qure.scheduling.api.dto.ScheduleExceptionRequest;
import com.beanstack.qure.scheduling.api.dto.ScheduleExceptionResponse;
import com.beanstack.qure.scheduling.exception.DoctorScheduleAccessDeniedException;
import com.beanstack.qure.scheduling.exception.InvalidScheduleExceptionRequestException;
import com.beanstack.qure.scheduling.exception.ScheduleExceptionConflictException;
import com.beanstack.qure.scheduling.exception.ScheduleExceptionNotFoundException;
import com.beanstack.qure.scheduling.domain.DoctorExceptionBreak;
import com.beanstack.qure.scheduling.domain.DoctorExceptionSession;
import com.beanstack.qure.scheduling.domain.DoctorScheduleException;
import com.beanstack.qure.scheduling.domain.ScheduleExceptionType;
import com.beanstack.qure.scheduling.infrastructure.DoctorExceptionBreakRepository;
import com.beanstack.qure.scheduling.infrastructure.DoctorExceptionSessionRepository;
import com.beanstack.qure.scheduling.infrastructure.DoctorScheduleExceptionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class DoctorScheduleExceptionService {

    private final DoctorProfileRepository doctorProfileRepository;
    private final UserRepository userRepository;
    private final DoctorScheduleExceptionRepository exceptionRepository;
    private final DoctorExceptionSessionRepository sessionRepository;
    private final DoctorExceptionBreakRepository breakRepository;

    public DoctorScheduleExceptionService(
            DoctorProfileRepository doctorProfileRepository,
            UserRepository userRepository,
            DoctorScheduleExceptionRepository exceptionRepository,
            DoctorExceptionSessionRepository sessionRepository,
            DoctorExceptionBreakRepository breakRepository
    ) {
        this.doctorProfileRepository = doctorProfileRepository;
        this.userRepository = userRepository;
        this.exceptionRepository = exceptionRepository;
        this.sessionRepository = sessionRepository;
        this.breakRepository = breakRepository;
    }

    @Transactional
    public ScheduleExceptionResponse createException(
            UUID userId,
            ScheduleExceptionRequest request
    ) {
        DoctorProfile doctorProfile = getApprovedDoctorProfileForUpdate(userId);

        validateExceptionRequest(request);

        var existing = exceptionRepository.findByDoctorProfileIdAndExceptionDate(
                doctorProfile.getId(),
                request.exceptionDate()
        );

        DoctorScheduleException exception;

        if (existing.isPresent()) {
            exception = existing.get();

            if (exception.isActive()) {
                throw new ScheduleExceptionConflictException(
                        "An active exception already exists for this date"
                );
            }

            exception.activate();
            exception.updateException(
                    request.exceptionDate(),
                    request.exceptionType(),
                    normalizeReason(request.reason())
            );
        } else {
            exception = new DoctorScheduleException(
                    doctorProfile.getId(),
                    request.exceptionDate(),
                    request.exceptionType(),
                    normalizeReason(request.reason())
            );
        }

        exception = exceptionRepository.save(exception);

        replaceSessions(exception.getId(), request.sessions());

        return mapToResponse(exception);
    }

    @Transactional
    public ScheduleExceptionResponse updateException(
            UUID userId,
            UUID exceptionId,
            ScheduleExceptionRequest request
    ) {
        DoctorProfile doctorProfile = getApprovedDoctorProfileForUpdate(userId);

        DoctorScheduleException exception = exceptionRepository
                .findByIdAndDoctorProfileIdForUpdate(
                        exceptionId,
                        doctorProfile.getId()
                )
                .orElseThrow(() -> new ScheduleExceptionNotFoundException(
                        "Schedule exception not found"
                ));

        if (!exception.isActive()) {
            throw new InvalidScheduleExceptionRequestException(
                    "An inactive exception cannot be updated"
            );
        }

        validateExceptionRequest(request);

        if (!exception.getExceptionDate().equals(request.exceptionDate())) {
            exceptionRepository
                    .findByDoctorProfileIdAndExceptionDate(
                            doctorProfile.getId(),
                            request.exceptionDate()
                    )
                    .ifPresent(existing -> {
                        if (!existing.getId().equals(exceptionId)) {
                            throw new ScheduleExceptionConflictException(
                                    "An exception already exists for the requested date"
                            );
                        }
                    });
        }

        exception.updateException(
                request.exceptionDate(),
                request.exceptionType(),
                normalizeReason(request.reason())
        );

        exception = exceptionRepository.save(exception);

        replaceSessions(exception.getId(), request.sessions());

        return mapToResponse(exception);
    }

    @Transactional
    public void deactivateException(
            UUID userId,
            UUID exceptionId
    ) {
        DoctorProfile doctorProfile = getApprovedDoctorProfileForUpdate(userId);

        DoctorScheduleException exception = exceptionRepository
                .findByIdAndDoctorProfileIdForUpdate(
                        exceptionId,
                        doctorProfile.getId()
                )
                .orElseThrow(() -> new ScheduleExceptionNotFoundException(
                        "Schedule exception not found"
                ));

        if (!exception.isActive()) {
            throw new InvalidScheduleExceptionRequestException(
                    "Schedule exception is already inactive"
            );
        }

        exception.deactivate();
        exceptionRepository.save(exception);
    }

    @Transactional(readOnly = true)
    public List<ScheduleExceptionResponse> getExceptions(UUID userId) {
        DoctorProfile doctorProfile = getDoctorProfile(userId);

        return exceptionRepository
                .findAllByDoctorProfileIdOrderByExceptionDateAsc(
                        doctorProfile.getId()
                )
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ScheduleExceptionResponse> getExceptionsBetween(
            UUID userId,
            LocalDate startDate,
            LocalDate endDate
    ) {
        DoctorProfile doctorProfile = getDoctorProfile(userId);

        if (startDate == null || endDate == null || startDate.isAfter(endDate)) {
            throw new InvalidScheduleExceptionRequestException(
                    "Start date must be on or before end date"
            );
        }

        return exceptionRepository
                .findAllByDoctorProfileIdAndExceptionDateBetweenAndActiveTrueOrderByExceptionDateAsc(
                        doctorProfile.getId(),
                        startDate,
                        endDate
                )
                .stream()
                .map(this::mapToResponse)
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
                    "Your doctor profile must be approved before managing exceptions"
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

    private void validateExceptionRequest(ScheduleExceptionRequest request) {
        if (request.exceptionDate() == null) {
            throw new InvalidScheduleExceptionRequestException(
                    "Exception date is required"
            );
        }

        if (request.exceptionDate().isBefore(LocalDate.now())) {
            throw new InvalidScheduleExceptionRequestException(
                    "Past dates cannot be configured"
            );
        }

        if (request.exceptionType() == null || request.sessions() == null) {
            throw new InvalidScheduleExceptionRequestException(
                    "Exception type and sessions are required"
            );
        }

        if (request.exceptionType() == ScheduleExceptionType.FULL_DAY_LEAVE
                && !request.sessions().isEmpty()) {
            throw new InvalidScheduleExceptionRequestException(
                    "Full-day leave cannot contain working sessions"
            );
        }

        if (request.exceptionType() == ScheduleExceptionType.CUSTOM_AVAILABILITY
                && request.sessions().isEmpty()) {
            throw new InvalidScheduleExceptionRequestException(
                    "Custom availability must contain at least one session"
            );
        }

        

        validateSessions(request.sessions());
    }

    private void validateSessions(List<ExceptionSessionRequest> sessions) {

        for (ExceptionSessionRequest session : sessions) {
            if (session == null
                    || session.startTime() == null
                    || session.endTime() == null) {
                throw new InvalidScheduleExceptionRequestException(
                        "Session and session times are required"
                );
            }
        }
        List<ExceptionSessionRequest> sortedSessions = sessions.stream()
                .sorted(Comparator.comparing(ExceptionSessionRequest::startTime))
                .toList();

        for (ExceptionSessionRequest session : sortedSessions) {
            if (session.startTime() == null
                    || session.endTime() == null
                    || !session.startTime().isBefore(session.endTime())) {
                throw new InvalidScheduleExceptionRequestException(
                        "Session start time must be before end time"
                );
            }

            if (session.slotDurationMinutes() == null
                    || session.slotDurationMinutes() < 5
                    || session.slotDurationMinutes() > 240) {
                throw new InvalidScheduleExceptionRequestException(
                        "Slot duration must be between 5 and 240 minutes"
                );
            }

            if (session.bufferMinutes() == null
                    || session.bufferMinutes() < 0
                    || session.bufferMinutes() > 60) {
                throw new InvalidScheduleExceptionRequestException(
                        "Buffer duration must be between 0 and 60 minutes"
                );
            }

            if (session.breaks() == null) {
                throw new InvalidScheduleExceptionRequestException(
                        "Breaks must be provided; use an empty list if there are none"
                );
            }

            validateBreaks(
                    session.startTime(),
                    session.endTime(),
                    session.breaks()
            );
        }

        for (int i = 1; i < sortedSessions.size(); i++) {
            ExceptionSessionRequest previous = sortedSessions.get(i - 1);
            ExceptionSessionRequest current = sortedSessions.get(i);

            if (current.startTime().isBefore(previous.endTime())) {
                throw new ScheduleExceptionConflictException(
                        "Custom availability sessions cannot overlap"
                );
            }
        }
    }

    private void validateBreaks(
            LocalTime sessionStart,
            LocalTime sessionEnd,
            List<ExceptionBreakRequest> breaks
    ) {


        for (ExceptionBreakRequest scheduleBreak : breaks) {
            if (scheduleBreak == null
                    || scheduleBreak.startTime() == null
                    || scheduleBreak.endTime() == null) {
                throw new InvalidScheduleExceptionRequestException(
                        "Break and break times are required"
                );
            }
        }
        List<ExceptionBreakRequest> sortedBreaks = breaks.stream()
                .sorted(Comparator.comparing(ExceptionBreakRequest::startTime))
                .toList();

        for (ExceptionBreakRequest scheduleBreak : sortedBreaks) {
            if (scheduleBreak.startTime() == null
                    || scheduleBreak.endTime() == null
                    || !scheduleBreak.startTime().isBefore(scheduleBreak.endTime())) {
                throw new InvalidScheduleExceptionRequestException(
                        "Break start time must be before break end time"
                );
            }

            if (scheduleBreak.startTime().isBefore(sessionStart)
                    || scheduleBreak.endTime().isAfter(sessionEnd)) {
                throw new InvalidScheduleExceptionRequestException(
                        "Break must be completely inside its working session"
                );
            }
        }

        for (int i = 1; i < sortedBreaks.size(); i++) {
            ExceptionBreakRequest previous = sortedBreaks.get(i - 1);
            ExceptionBreakRequest current = sortedBreaks.get(i);

            if (current.startTime().isBefore(previous.endTime())) {
                throw new ScheduleExceptionConflictException(
                        "Breaks within a session cannot overlap"
                );
            }
        }
    }

    private void replaceSessions(
            UUID exceptionId,
            List<ExceptionSessionRequest> requests
    ) {
        List<DoctorExceptionSession> existingSessions =
                sessionRepository.findAllByExceptionIdOrderByStartTimeAsc(exceptionId);

        if (!existingSessions.isEmpty()) {
            for (DoctorExceptionSession existingSession : existingSessions) {
                breakRepository.deleteAllByExceptionSessionId(existingSession.getId());
            }
            breakRepository.flush();

            sessionRepository.deleteAllByExceptionId(exceptionId);
            sessionRepository.flush();
        }

        if (requests == null || requests.isEmpty()) {
            return;
        }

        List<DoctorExceptionSession> sessionsToSave = new ArrayList<>(requests.size());
        for (ExceptionSessionRequest request : requests) {
            sessionsToSave.add(new DoctorExceptionSession(
                    exceptionId,
                    request.startTime(),
                    request.endTime(),
                    request.slotDurationMinutes(),
                    request.bufferMinutes()
            ));
        }

        List<DoctorExceptionSession> savedSessions = sessionRepository.saveAll(sessionsToSave);

        List<DoctorExceptionBreak> breaksToSave = new ArrayList<>();
        for (int i = 0; i < requests.size(); i++) {
            UUID sessionId = savedSessions.get(i).getId();
            List<ExceptionBreakRequest> sessionBreaks = requests.get(i).breaks();

            if (sessionBreaks != null && !sessionBreaks.isEmpty()) {
                for (ExceptionBreakRequest breakRequest : sessionBreaks) {
                    breaksToSave.add(new DoctorExceptionBreak(
                            sessionId,
                            breakRequest.startTime(),
                            breakRequest.endTime()
                    ));
                }
            }
        }

        if (!breaksToSave.isEmpty()) {
            breakRepository.saveAll(breaksToSave);
        }
    }

    private ScheduleExceptionResponse mapToResponse(
            DoctorScheduleException exception
    ) {
        List<ExceptionSessionResponse> sessionResponses =
                sessionRepository
                        .findAllByExceptionIdOrderByStartTimeAsc(exception.getId())
                        .stream()
                        .map(this::mapSessionToResponse)
                        .toList();

        return new ScheduleExceptionResponse(
                exception.getId(),
                exception.getExceptionDate(),
                exception.getExceptionType(),
                exception.getReason(),
                exception.isActive(),
                sessionResponses,
                exception.getCreatedAt(),
                exception.getUpdatedAt()
        );
    }

    private ExceptionSessionResponse mapSessionToResponse(
            DoctorExceptionSession session
    ) {
        List<ExceptionBreakResponse> breakResponses =
                breakRepository
                        .findAllByExceptionSessionIdOrderByStartTimeAsc(session.getId())
                        .stream()
                        .map(scheduleBreak -> new ExceptionBreakResponse(
                                scheduleBreak.getId(),
                                scheduleBreak.getStartTime(),
                                scheduleBreak.getEndTime()
                        ))
                        .toList();

        return new ExceptionSessionResponse(
                session.getId(),
                session.getStartTime(),
                session.getEndTime(),
                session.getSlotDurationMinutes(),
                session.getBufferMinutes(),
                breakResponses
        );
    }

    private String normalizeReason(String reason) {
        if (reason == null || reason.isBlank()) {
            return null;
        }

        return reason.trim();
    }
}