package com.beanstack.qure.doctor.application;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.beanstack.qure.doctor.api.dto.DoctorDirectoryItemResponse;
import com.beanstack.qure.doctor.api.dto.DoctorDirectoryResponse;
import com.beanstack.qure.doctor.domain.DoctorProfile;
import com.beanstack.qure.doctor.domain.DoctorProfileStatus;
import com.beanstack.qure.doctor.infrastructure.DoctorProfileRepository;
import com.beanstack.qure.identity.domain.Role;

@Service
public class DoctorDirectoryService {

    private final DoctorProfileRepository doctorProfileRepository;

    public DoctorDirectoryService(
            DoctorProfileRepository doctorProfileRepository) {
        this.doctorProfileRepository = doctorProfileRepository;
    }

    @Transactional(readOnly = true)
    public DoctorDirectoryResponse searchDoctors(
            String specialization,
            String department,
            String search,
            int page,
            int size) {

        if (page < 0) {
            throw new IllegalArgumentException(
                    "Page number cannot be negative"
            );
        }

        if (size < 1 || size > 50) {
            throw new IllegalArgumentException(
                    "Page size must be between 1 and 50"
            );
        }

        String normalizedSpecialization = normalize(specialization);
        String normalizedDepartment = normalize(department);
        String normalizedSearch = normalize(search);

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.ASC, "displayName")
        );

        Page<DoctorProfile> doctorPage =
                doctorProfileRepository.findVisibleDoctors(
                        DoctorProfileStatus.APPROVED,
                        Role.DOCTOR,
                        normalizedSpecialization,
                        normalizedDepartment,
                        normalizedSearch,
                        pageable
                );

        return new DoctorDirectoryResponse(
                doctorPage.getContent()
                        .stream()
                        .map(this::mapToResponse)
                        .toList(),
                doctorPage.getNumber(),
                doctorPage.getSize(),
                doctorPage.getTotalElements(),
                doctorPage.getTotalPages(),
                doctorPage.isFirst(),
                doctorPage.isLast()
        );
    }

    private DoctorDirectoryItemResponse mapToResponse(
            DoctorProfile profile) {

        return new DoctorDirectoryItemResponse(
                profile.getId(),
                profile.getDisplayName(),
                profile.getSpecialization(),
                profile.getQualifications(),
                profile.getExperienceYears(),
                profile.getBio(),
                profile.getDepartment(),
                profile.getConsultationFee(),
                profile.getClinicAddress()
        );
    }

    private String normalize(String value) {
        return value == null || value.isBlank()
                ? null
                : value.trim();
    }
}