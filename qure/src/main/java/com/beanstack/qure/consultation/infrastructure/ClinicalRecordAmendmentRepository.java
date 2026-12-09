package com.beanstack.qure.consultation.infrastructure;

import com.beanstack.qure.consultation.domain.ClinicalRecordAmendment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ClinicalRecordAmendmentRepository
        extends JpaRepository<ClinicalRecordAmendment, UUID> {

    List<ClinicalRecordAmendment>
    findByConsultationIdOrderByCreatedAtDesc(UUID consultationId);
}