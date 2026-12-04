package com.beanstack.qure.queue.api;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import com.beanstack.qure.queue.application.DoctorQueueCommandService;
import com.beanstack.qure.queue.application.DoctorQueueManagementService;
import com.beanstack.qure.queue.application.DoctorQueueQueryService;

class DoctorQueueControllerTest {

    @Test
    void queueByDateUsesAuthenticatedJwtSubjectAsDoctorUserId() {
        DoctorQueueQueryService queueQueryService =
                mock(DoctorQueueQueryService.class);
        DoctorQueueCommandService queueCommandService =
                mock(DoctorQueueCommandService.class);
        DoctorQueueManagementService queueManagementService =
                mock(DoctorQueueManagementService.class);
        DoctorQueueController controller =
                new DoctorQueueController(
                        queueQueryService,
                        queueCommandService,
                        queueManagementService

                );
        UUID userId = UUID.randomUUID();
        LocalDate date = LocalDate.of(2026, 12, 1);
        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .subject(userId.toString())
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(60))
                .build();

        controller.getQueueByDate(date, jwt);

        verify(queueQueryService).getQueueByDate(userId, date);
    }

    @Test
    void callNextUsesAuthenticatedJwtSubjectAsDoctorUserId() {
        DoctorQueueQueryService queueQueryService =
                mock(DoctorQueueQueryService.class);
        DoctorQueueCommandService queueCommandService =
                mock(DoctorQueueCommandService.class);
        DoctorQueueManagementService queueManagementService =
                mock(DoctorQueueManagementService.class);
        DoctorQueueController controller =
                new DoctorQueueController(
                        queueQueryService,
                        queueCommandService,
                        queueManagementService
                );
        UUID userId = UUID.randomUUID();
        UUID appointmentId = UUID.randomUUID();
        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .subject(userId.toString())
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(60))
                .build();
        when(queueCommandService.callNextPatient(userId))
                .thenReturn(appointmentId);

        controller.callNextPatient(jwt);

        verify(queueCommandService).callNextPatient(userId);
    }
}
