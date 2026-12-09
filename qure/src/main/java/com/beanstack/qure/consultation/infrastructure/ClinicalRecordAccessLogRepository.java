package com.beanstack.qure.consultation.infrastructure;

import com.beanstack.qure.consultation.domain.ClinicalRecordAccessLog;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ClinicalRecordAccessLogRepository
        extends JpaRepository<ClinicalRecordAccessLog, UUID> {
}