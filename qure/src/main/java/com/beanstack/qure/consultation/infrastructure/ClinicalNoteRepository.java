
package com.beanstack.qure.consultation.infrastructure;

import com.beanstack.qure.consultation.domain.ClinicalNote;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ClinicalNoteRepository
        extends JpaRepository<ClinicalNote, UUID> {

    Optional<ClinicalNote> findByConsultationId(UUID consultationId);
}
