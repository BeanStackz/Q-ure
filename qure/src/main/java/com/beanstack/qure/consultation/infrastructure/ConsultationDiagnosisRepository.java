
package com.beanstack.qure.consultation.infrastructure;

import com.beanstack.qure.consultation.domain.ConsultationDiagnosis;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ConsultationDiagnosisRepository
        extends JpaRepository<ConsultationDiagnosis, UUID> {

    List<ConsultationDiagnosis>
    findByConsultationIdOrderByCreatedAtAsc(UUID consultationId);

    boolean existsByConsultationIdAndDiagnosisType(
            UUID consultationId,
            com.beanstack.qure.consultation.domain.DiagnosisType diagnosisType
    );
}
