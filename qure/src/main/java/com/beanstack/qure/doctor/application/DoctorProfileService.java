package com.beanstack.qure.doctor.application;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.beanstack.qure.doctor.api.dto.DoctorProfileRequest;
import com.beanstack.qure.doctor.api.dto.DoctorProfileResponse;
import com.beanstack.qure.doctor.exception.DoctorAccountNotFoundException;
import com.beanstack.qure.doctor.exception.DoctorProfileAlreadyExistsException;
import com.beanstack.qure.doctor.exception.DoctorProfileNotFoundException;
import com.beanstack.qure.doctor.exception.InvalidDoctorAccountException;
import com.beanstack.qure.doctor.domain.DoctorProfile;
import com.beanstack.qure.doctor.domain.DoctorProfileStatus;
import com.beanstack.qure.doctor.infrastructure.DoctorProfileRepository;
import com.beanstack.qure.identity.domain.Role;
import com.beanstack.qure.identity.domain.User;
import com.beanstack.qure.identity.infrastructure.UserRepository;

@Service
public class DoctorProfileService {

    private final DoctorProfileRepository doctorProfileRepository;
    private final UserRepository userRepository;

    public DoctorProfileService(
            DoctorProfileRepository doctorProfileRepository,
            UserRepository userRepository) {

        this.doctorProfileRepository = doctorProfileRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public DoctorProfileResponse createProfile(
            UUID doctorUserId,
            DoctorProfileRequest request) {

        User doctor = getDoctorAccount(doctorUserId);

        if (doctorProfileRepository.existsByUserId(doctorUserId)) {
            throw new DoctorProfileAlreadyExistsException();
        }

        DoctorProfile profile = new DoctorProfile(
                doctor.getId(),
                normalize(request.displayName()),
                normalize(request.specialization()),
                normalize(request.qualifications()),
                request.experienceYears(),
                normalize(request.bio()),
                normalize(request.department()),
                request.consultationFee(),
                normalize(request.clinicAddress())
        );

        return mapToResponse(doctorProfileRepository.save(profile));
    }

    @Transactional
    public DoctorProfileResponse adminUpdateProfile(
            UUID doctorUserId,
            DoctorProfileRequest request) {

        getDoctorAccount(doctorUserId);

        DoctorProfile profile = doctorProfileRepository
                .findByUserId(doctorUserId)
                .orElseThrow(DoctorProfileNotFoundException::new);

        profile.updateProfessionalDetails(
                normalize(request.displayName()),
                normalize(request.specialization()),
                normalize(request.qualifications()),
                request.experienceYears(),
                normalize(request.bio()),
                normalize(request.department()),
                request.consultationFee(),
                normalize(request.clinicAddress())
        );

        return mapToResponse(doctorProfileRepository.save(profile));
    }

    @Transactional(readOnly = true)
    public DoctorProfileResponse getOwnProfile(UUID doctorUserId) {

        getDoctorAccount(doctorUserId);

        DoctorProfile profile = doctorProfileRepository
                .findByUserId(doctorUserId)
                .orElseThrow(DoctorProfileNotFoundException::new);

        return mapToResponse(profile);
    }

    @Transactional
    public DoctorProfileResponse updateOwnProfile(
            UUID doctorUserId,
            DoctorProfileRequest request) {

        getDoctorAccount(doctorUserId);

        DoctorProfile profile = doctorProfileRepository
                .findByUserId(doctorUserId)
                .orElseThrow(DoctorProfileNotFoundException::new);

        profile.updateDoctorDetails(
                normalize(request.displayName()),
                normalize(request.specialization()),
                normalize(request.qualifications()),
                request.experienceYears(),
                normalize(request.bio()),
                normalize(request.department()),
                normalize(request.clinicAddress())
        );

        return mapToResponse(doctorProfileRepository.save(profile));
    }

    @Transactional
    public DoctorProfileResponse updateProfileStatus(
            UUID doctorUserId,
            DoctorProfileStatus status) {

        DoctorProfile profile = doctorProfileRepository
                .findByUserId(doctorUserId)
                .orElseThrow(DoctorProfileNotFoundException::new);

        if (status == DoctorProfileStatus.APPROVED) {
            profile.approve();
        } else if (status == DoctorProfileStatus.REJECTED) {
            profile.reject();
        } else {
            throw new InvalidDoctorAccountException(
                    "Admin can only approve or reject a doctor profile"
            );
        }

        return mapToResponse(doctorProfileRepository.save(profile));
    }

    private User getDoctorAccount(UUID doctorUserId) {

        User doctor = userRepository.findById(doctorUserId)
                .orElseThrow(DoctorAccountNotFoundException::new);

        if (doctor.getRole() != Role.DOCTOR) {
            throw new InvalidDoctorAccountException(
                    "The specified account does not belong to a doctor"
            );
        }

        return doctor;
    }

    private DoctorProfileResponse mapToResponse(DoctorProfile profile) {

        return new DoctorProfileResponse(
                profile.getId(),
                profile.getUserId(),
                profile.getDisplayName(),
                profile.getSpecialization(),
                profile.getQualifications(),
                profile.getExperienceYears(),
                profile.getBio(),
                profile.getDepartment(),
                profile.getConsultationFee(),
                profile.getClinicAddress(),
                profile.getProfileStatus(),
                profile.getCreatedAt(),
                profile.getUpdatedAt()
        );
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}