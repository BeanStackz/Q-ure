package com.beanstack.qure.doctor.api.dto;

import java.util.List;

public record DoctorDirectoryResponse(
    List<DoctorDirectoryItemResponse> doctors,
    int page,
    int size,
    long totalElements,
    int totalPages,
    boolean first,
    boolean last
) {}