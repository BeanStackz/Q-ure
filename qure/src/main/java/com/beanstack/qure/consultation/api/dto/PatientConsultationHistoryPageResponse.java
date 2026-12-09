package com.beanstack.qure.consultation.api.dto;

import java.util.List;

public record PatientConsultationHistoryPageResponse(
        List<PatientConsultationSummaryResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {
}