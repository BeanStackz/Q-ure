package com.beanstack.qure.consultation.application;

import com.beanstack.qure.consultation.api.dto.ConsultationVitalsRequest;
import com.beanstack.qure.consultation.api.dto.ConsultationVitalsResponse;
import com.beanstack.qure.consultation.domain.Consultation;
import com.beanstack.qure.consultation.domain.ConsultationStatus;
import com.beanstack.qure.consultation.domain.ConsultationVitals;
import com.beanstack.qure.consultation.infrastructure.ConsultationRepository;
import com.beanstack.qure.consultation.infrastructure.ConsultationVitalsRepository;
import com.beanstack.qure.doctor.domain.DoctorProfile;
import com.beanstack.qure.doctor.domain.DoctorProfileStatus;
import com.beanstack.qure.doctor.infrastructure.DoctorProfileRepository;
import com.beanstack.qure.identity.domain.Role;
import com.beanstack.qure.identity.domain.User;
import com.beanstack.qure.identity.infrastructure.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
public class ConsultationVitalsService {

    private final ConsultationRepository consultationRepository;
    private final ConsultationVitalsRepository vitalsRepository;
    private final DoctorProfileRepository doctorProfileRepository;
    private final UserRepository userRepository;

    public ConsultationVitalsService(
            ConsultationRepository consultationRepository,
            ConsultationVitalsRepository vitalsRepository,
            DoctorProfileRepository doctorProfileRepository,
            UserRepository userRepository
    ) {
        this.consultationRepository = consultationRepository;
        this.vitalsRepository = vitalsRepository;
        this.doctorProfileRepository = doctorProfileRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ConsultationVitalsResponse saveVitals(
            UUID doctorUserId,
            UUID consultationId,
            ConsultationVitalsRequest request
    ) {
        DoctorProfile doctorProfile =
                getAuthorizedDoctorProfile(doctorUserId);

        Consultation consultation = consultationRepository
                .findByIdForUpdate(consultationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Consultation not found"
                ));

        if (!consultation.getDoctorProfileId()
                .equals(doctorProfile.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Consultation not found"
            );
        }

        ensureConsultationInProgress(consultation);

        ConsultationVitals vitals = vitalsRepository
                .findByConsultationId(consultationId)
                .orElseGet(() -> new ConsultationVitals(
                        consultationId,
                        doctorUserId,
                        request.systolicBp(),
                        request.diastolicBp(),
                        request.heartRate(),
                        request.temperatureCelsius(),
                        request.respiratoryRate(),
                        request.oxygenSaturation(),
                        request.heightCm(),
                        request.weightKg()
                ));

        if (vitals.getId() != null) {
            vitals.updateMeasurements(
                    request.systolicBp(),
                    request.diastolicBp(),
                    request.heartRate(),
                    request.temperatureCelsius(),
                    request.respiratoryRate(),
                    request.oxygenSaturation(),
                    request.heightCm(),
                    request.weightKg()
            );
        }

        return toResponse(vitalsRepository.save(vitals));
    }

    @Transactional(readOnly = true)
    public ConsultationVitalsResponse getVitals(
            UUID doctorUserId,
            UUID consultationId
    ) {
        DoctorProfile doctorProfile =
                getAuthorizedDoctorProfile(doctorUserId);

        Consultation consultation = consultationRepository
                .findById(consultationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Consultation not found"
                ));

        if (!consultation.getDoctorProfileId()
                .equals(doctorProfile.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Consultation not found"
            );
        }

        ConsultationVitals vitals = vitalsRepository
                .findByConsultationId(consultationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Vitals not found for this consultation"
                ));

        return toResponse(vitals);
    }

    private DoctorProfile getAuthorizedDoctorProfile(UUID doctorUserId) {
        User user = userRepository.findById(doctorUserId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Doctor account not found"
                ));

        if (user.getRole() != Role.DOCTOR
                || !user.isActive()
                || !user.isEmailVerified()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Doctor account is not authorized"
            );
        }

        DoctorProfile doctorProfile = doctorProfileRepository
                .findByUserId(doctorUserId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Doctor profile not found"
                ));

        if (doctorProfile.getProfileStatus()
                != DoctorProfileStatus.APPROVED) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Doctor profile is not approved"
            );
        }

        return doctorProfile;
    }

    private void ensureConsultationInProgress(
            Consultation consultation
    ) {
        if (consultation.getStatus()
                != ConsultationStatus.IN_PROGRESS) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Vitals can only be modified during an active consultation"
            );
        }
    }

    private ConsultationVitalsResponse toResponse(
            ConsultationVitals vitals
    ) {
        return new ConsultationVitalsResponse(
                vitals.getId(),
                vitals.getConsultationId(),
                vitals.getRecordedByUserId(),
                vitals.getSystolicBp(),
                vitals.getDiastolicBp(),
                vitals.getHeartRate(),
                vitals.getTemperatureCelsius(),
                vitals.getRespiratoryRate(),
                vitals.getOxygenSaturation(),
                vitals.getHeightCm(),
                vitals.getWeightKg(),
                vitals.getBmi(),
                vitals.getRecordedAt(),
                vitals.getCreatedAt(),
                vitals.getUpdatedAt()
        );
    }
}