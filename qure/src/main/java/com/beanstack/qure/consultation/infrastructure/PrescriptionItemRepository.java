package com.beanstack.qure.consultation.infrastructure;

import com.beanstack.qure.consultation.domain.PrescriptionItem;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PrescriptionItemRepository
        extends JpaRepository<PrescriptionItem, UUID> {

    List<PrescriptionItem> findByPrescriptionIdOrderByCreatedAtAsc(
            UUID prescriptionId
    );

    Optional<PrescriptionItem> findByIdAndPrescriptionId(
            UUID id,
            UUID prescriptionId
    );

    long countByPrescriptionId(UUID prescriptionId);
}