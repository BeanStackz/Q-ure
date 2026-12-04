package com.beanstack.qure.queue.application;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import com.beanstack.qure.appointment.domain.Appointment;
import com.beanstack.qure.queue.domain.DoctorDailyQueue;
import com.beanstack.qure.queue.domain.DoctorQueueEntry;
import com.beanstack.qure.queue.domain.QueueStatus;
import com.beanstack.qure.queue.infrastructure.DoctorDailyQueueRepository;
import com.beanstack.qure.queue.infrastructure.DoctorQueueEntryRepository;

class QueueEntryServiceTest {

    @Test
    void publishesAfterCreatingQueueEntry() {
        UUID appointmentId = UUID.randomUUID();
        UUID doctorProfileId = UUID.randomUUID();
        UUID dailyQueueId = UUID.randomUUID();
        OffsetDateTime now = OffsetDateTime.parse("2026-12-04T10:00:00+05:30");

        Appointment appointment = mock(Appointment.class);
        when(appointment.getId()).thenReturn(appointmentId);
        when(appointment.getDoctorProfileId()).thenReturn(doctorProfileId);
        when(appointment.getStartAt()).thenReturn(now);

        DoctorQueueEntryRepository queueEntryRepository =
                mock(DoctorQueueEntryRepository.class);
        when(queueEntryRepository.findByAppointmentId(appointmentId))
                .thenReturn(Optional.empty());
        when(queueEntryRepository.saveAndFlush(any(DoctorQueueEntry.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        DoctorDailyQueueRepository dailyQueueRepository =
                mock(DoctorDailyQueueRepository.class);
        DoctorDailyQueue dailyQueue = mock(DoctorDailyQueue.class);
        when(dailyQueueRepository.findByDoctorAndDateForUpdate(
                doctorProfileId,
                now.toLocalDate()
        )).thenReturn(Optional.of(dailyQueue));
        when(dailyQueue.getId()).thenReturn(dailyQueueId);
        when(dailyQueue.getDoctorProfileId()).thenReturn(doctorProfileId);
        when(dailyQueue.getStatus()).thenReturn(QueueStatus.OPEN);
        when(dailyQueue.allocateNextQueueNumber(now)).thenReturn(1);

        QueueEventPublisher queueEventPublisher =
                mock(QueueEventPublisher.class);
        QueueEntryService service = new QueueEntryService(
                dailyQueueRepository,
                queueEntryRepository,
                ZoneId.of("Asia/Kolkata"),
                queueEventPublisher
        );

        service.createEntryForCheckIn(appointment, now);

        InOrder inOrder = inOrder(queueEntryRepository, queueEventPublisher);
        inOrder.verify(queueEntryRepository)
                .saveAndFlush(any(DoctorQueueEntry.class));
        inOrder.verify(queueEventPublisher)
                .publish(dailyQueueId, doctorProfileId, now);
    }

    @Test
    void doesNotPublishAgainForAnExistingQueueEntry() {
        UUID appointmentId = UUID.randomUUID();
        Appointment appointment = mock(Appointment.class);
        when(appointment.getId()).thenReturn(appointmentId);

        DoctorQueueEntryRepository queueEntryRepository =
                mock(DoctorQueueEntryRepository.class);
        DoctorQueueEntry existingEntry = mock(DoctorQueueEntry.class);
        when(queueEntryRepository.findByAppointmentId(appointmentId))
                .thenReturn(Optional.of(existingEntry));

        DoctorDailyQueueRepository dailyQueueRepository =
                mock(DoctorDailyQueueRepository.class);
        QueueEventPublisher queueEventPublisher =
                mock(QueueEventPublisher.class);
        QueueEntryService service = new QueueEntryService(
                dailyQueueRepository,
                queueEntryRepository,
                ZoneId.of("Asia/Kolkata"),
                queueEventPublisher
        );

        assertSame(existingEntry, service.createEntryForCheckIn(
                appointment,
                OffsetDateTime.parse("2026-12-04T10:00:00+05:30")
        ));

        verifyNoInteractions(dailyQueueRepository, queueEventPublisher);
    }
}
