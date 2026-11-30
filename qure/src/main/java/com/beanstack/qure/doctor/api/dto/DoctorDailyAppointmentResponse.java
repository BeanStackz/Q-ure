package com.beanstack.qure.doctor.api.dto;

import java.time.LocalDate;
import java.util.List;

public record DoctorDailyAppointmentResponse(

        LocalDate date,

        int totalAppointments,

        int scheduledAppointments,

        int checkedInAppointments,

        int inProgressAppointments,

        int completedAppointments,

        int cancelledAppointments,

        int noShowAppointments,

        List<DoctorAppointmentResponse> appointments

) {}