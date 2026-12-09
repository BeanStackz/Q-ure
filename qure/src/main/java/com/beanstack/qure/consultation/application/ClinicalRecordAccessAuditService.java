package com.beanstack.qure.consultation.application;

import com.beanstack.qure.consultation.domain.ClinicalRecordAccessLog;
import com.beanstack.qure.consultation.domain.ClinicalRecordAccessorRole;
import com.beanstack.qure.consultation.infrastructure.ClinicalRecordAccessLogRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class ClinicalRecordAccessAuditService {

    private final ClinicalRecordAccessLogRepository accessLogRepository;

    public ClinicalRecordAccessAuditService(
            ClinicalRecordAccessLogRepository accessLogRepository
    ) {
        this.accessLogRepository = accessLogRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordAccess(
            UUID consultationId,
            UUID userId,
            ClinicalRecordAccessorRole accessorRole
    ) {
        ClinicalRecordAccessLog accessLog =
                new ClinicalRecordAccessLog(
                        consultationId,
                        userId,
                        accessorRole
                );

        accessLogRepository.save(accessLog);
    }
}