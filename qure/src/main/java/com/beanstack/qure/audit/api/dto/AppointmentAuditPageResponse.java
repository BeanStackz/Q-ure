package com.beanstack.qure.audit.api.dto;

import java.util.List;

public record AppointmentAuditPageResponse(
        List<AppointmentAuditResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {
}