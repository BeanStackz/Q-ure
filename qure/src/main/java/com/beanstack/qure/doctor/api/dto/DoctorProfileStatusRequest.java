package com.beanstack.qure.doctor.api.dto;

import com.beanstack.qure.doctor.domain.DoctorProfileStatus;

import jakarta.validation.constraints.NotNull;

public record DoctorProfileStatusRequest(
    @NotNull
    DoctorProfileStatus status
) {}