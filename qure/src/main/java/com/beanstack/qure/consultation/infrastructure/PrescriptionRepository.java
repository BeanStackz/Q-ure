package com.beanstack.qure.consultation.infrastructure;

import com.beanstack.qure.consultation.domain.Prescription;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PrescriptionRepository
        extends JpaRepository<Prescription, UUID> {

    Optional<Prescription> findByConsultationId(UUID consultationId);

    boolean existsByConsultationId(UUID consultationId);
}