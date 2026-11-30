package com.beanstack.qure.doctor.application;

import com.beanstack.qure.doctor.exception.DoctorProfileNotFoundException;
import com.beanstack.qure.doctor.domain.DoctorProfile;
import com.beanstack.qure.doctor.infrastructure.DoctorProfileRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class DoctorBookingLockService {

    private final DoctorProfileRepository doctorProfileRepository;

    public DoctorBookingLockService(
            DoctorProfileRepository doctorProfileRepository
    ) {
        this.doctorProfileRepository = doctorProfileRepository;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public DoctorProfile lockDoctorForBooking(UUID doctorProfileId) {

        return doctorProfileRepository
                .findByIdForUpdate(doctorProfileId)
                .orElseThrow(() -> new DoctorProfileNotFoundException(
                        "Doctor profile not found"
                ));
    }
}