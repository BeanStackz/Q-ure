package com.beanstack.qure.doctor.api.dto;

import java.util.List;

public record DoctorAppointmentPageResponse(

        List<DoctorAppointmentResponse> content,

        int page,

        int size,

        long totalElements,

        int totalPages,

        boolean first,

        boolean last

) {}