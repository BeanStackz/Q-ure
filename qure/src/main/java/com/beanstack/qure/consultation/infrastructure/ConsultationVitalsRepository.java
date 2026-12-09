package com.beanstack.qure.consultation.infrastructure;

import com.beanstack.qure.consultation.domain.ConsultationVitals;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ConsultationVitalsRepository
        extends JpaRepository<ConsultationVitals, UUID> {

    Optional<ConsultationVitals> findByConsultationId(
            UUID consultationId
    );

    boolean existsByConsultationId(UUID consultationId);
}