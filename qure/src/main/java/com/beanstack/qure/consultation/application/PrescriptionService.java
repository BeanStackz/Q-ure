package com.beanstack.qure.consultation.application;

import com.beanstack.qure.consultation.api.dto.PrescriptionItemRequest;
import com.beanstack.qure.consultation.api.dto.PrescriptionItemResponse;
import com.beanstack.qure.consultation.api.dto.PrescriptionResponse;
import com.beanstack.qure.consultation.domain.Consultation;
import com.beanstack.qure.consultation.domain.ConsultationStatus;
import com.beanstack.qure.consultation.domain.Prescription;
import com.beanstack.qure.consultation.domain.PrescriptionItem;
import com.beanstack.qure.consultation.domain.PrescriptionStatus;
import com.beanstack.qure.consultation.infrastructure.ConsultationRepository;
import com.beanstack.qure.consultation.infrastructure.PrescriptionItemRepository;
import com.beanstack.qure.consultation.infrastructure.PrescriptionRepository;
import com.beanstack.qure.doctor.domain.DoctorProfile;
import com.beanstack.qure.doctor.domain.DoctorProfileStatus;
import com.beanstack.qure.doctor.exception.DoctorAccountNotFoundException;
import com.beanstack.qure.doctor.exception.DoctorProfileNotFoundException;
import com.beanstack.qure.doctor.exception.InvalidDoctorAccountException;
import com.beanstack.qure.doctor.infrastructure.DoctorProfileRepository;
import com.beanstack.qure.identity.domain.Role;
import com.beanstack.qure.identity.domain.User;
import com.beanstack.qure.identity.infrastructure.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class PrescriptionService {

    private final ConsultationRepository consultationRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final PrescriptionItemRepository itemRepository;
    private final DoctorProfileRepository doctorProfileRepository;
    private final UserRepository userRepository;

    public PrescriptionService(
            ConsultationRepository consultationRepository,
            PrescriptionRepository prescriptionRepository,
            PrescriptionItemRepository itemRepository,
            DoctorProfileRepository doctorProfileRepository,
            UserRepository userRepository
    ) {
        this.consultationRepository = consultationRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.itemRepository = itemRepository;
        this.doctorProfileRepository = doctorProfileRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public PrescriptionResponse createDraft(
            UUID doctorUserId,
            UUID consultationId
    ) {
        Consultation consultation = getLockedConsultation(
                doctorUserId,
                consultationId
        );

        ensureConsultationInProgress(consultation);

        if (prescriptionRepository.existsByConsultationId(consultationId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A prescription already exists for this consultation"
            );
        }

        Prescription prescription = new Prescription(
                consultationId,
                doctorUserId
        );

        return toPrescriptionResponse(
                prescriptionRepository.save(prescription)
        );
    }

    @Transactional(readOnly = true)
    public PrescriptionResponse getPrescription(
            UUID doctorUserId,
            UUID consultationId
    ) {
        getAuthorizedConsultation(doctorUserId, consultationId);

        Prescription prescription = prescriptionRepository
                .findByConsultationId(consultationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Prescription not found"
                ));

        return toPrescriptionResponse(prescription);
    }

    @Transactional
    public PrescriptionResponse addItem(
            UUID doctorUserId,
            UUID consultationId,
            PrescriptionItemRequest request
    ) {
        Consultation consultation = getLockedConsultation(
                doctorUserId,
                consultationId
        );

        ensureConsultationInProgress(consultation);

        Prescription prescription = getDraftPrescription(consultationId);

        PrescriptionItem item = new PrescriptionItem(
                prescription.getId(),
                request.medicineName().trim(),
                request.strength().trim(),
                request.dosage().trim(),
                request.route().trim(),
                request.frequency().trim(),
                request.durationDays(),
                request.quantity(),
                request.instructions()
        );

        itemRepository.save(item);

        return toPrescriptionResponse(prescription);
    }

    @Transactional
    public PrescriptionResponse updateItem(
            UUID doctorUserId,
            UUID consultationId,
            UUID itemId,
            PrescriptionItemRequest request
    ) {
        Consultation consultation = getLockedConsultation(
                doctorUserId,
                consultationId
        );

        ensureConsultationInProgress(consultation);

        Prescription prescription = getDraftPrescription(consultationId);

        PrescriptionItem item = itemRepository
                .findByIdAndPrescriptionId(itemId, prescription.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Prescription item not found"
                ));

        item.updateDetails(
                request.medicineName().trim(),
                request.strength().trim(),
                request.dosage().trim(),
                request.route().trim(),
                request.frequency().trim(),
                request.durationDays(),
                request.quantity(),
                request.instructions()
        );

        itemRepository.save(item);

        return toPrescriptionResponse(prescription);
    }

    @Transactional
    public PrescriptionResponse removeItem(
            UUID doctorUserId,
            UUID consultationId,
            UUID itemId
    ) {
        Consultation consultation = getLockedConsultation(
                doctorUserId,
                consultationId
        );

        ensureConsultationInProgress(consultation);

        Prescription prescription = getDraftPrescription(consultationId);

        PrescriptionItem item = itemRepository
                .findByIdAndPrescriptionId(itemId, prescription.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Prescription item not found"
                ));

        itemRepository.delete(item);

        return toPrescriptionResponse(prescription);
    }

    @Transactional
    public PrescriptionResponse finalizePrescription(
            UUID doctorUserId,
            UUID consultationId
    ) {
        Consultation consultation = getLockedConsultation(
                doctorUserId,
                consultationId
        );

        ensureConsultationInProgress(consultation);

        Prescription prescription = getDraftPrescription(consultationId);

        long itemCount = itemRepository.countByPrescriptionId(
                prescription.getId()
        );

        if (itemCount == 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A prescription must contain at least one medicine item"
            );
        }

        prescription.finalizePrescription(Instant.now());

        prescriptionRepository.save(prescription);

        return toPrescriptionResponse(prescription);
    }

    private Prescription getDraftPrescription(UUID consultationId) {
        Prescription prescription = prescriptionRepository
                .findByConsultationId(consultationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Create a prescription draft before adding medicines"
                ));

        if (prescription.getStatus() != PrescriptionStatus.DRAFT) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Finalized prescriptions cannot be modified"
            );
        }

        return prescription;
    }

    private Consultation getLockedConsultation(
            UUID doctorUserId,
            UUID consultationId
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

        return consultation;
    }

    private Consultation getAuthorizedConsultation(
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

        return consultation;
    }

    private DoctorProfile getAuthorizedDoctorProfile(UUID doctorUserId) {
        User doctorUser = userRepository.findById(doctorUserId)
                .orElseThrow(DoctorAccountNotFoundException::new);

        if (doctorUser.getRole() != Role.DOCTOR
                || !doctorUser.isActive()
                || !doctorUser.isEmailVerified()) {
            throw new InvalidDoctorAccountException(
                    "Doctor account is not eligible to manage prescriptions"
            );
        }

        DoctorProfile doctorProfile = doctorProfileRepository
                .findByUserId(doctorUserId)
                .orElseThrow(DoctorProfileNotFoundException::new);

        if (doctorProfile.getProfileStatus() != DoctorProfileStatus.APPROVED) {
            throw new InvalidDoctorAccountException(
                    "Doctor profile is not approved"
            );
        }

        return doctorProfile;
    }

    private void ensureConsultationInProgress(
            Consultation consultation
    ) {
        if (consultation.getStatus() != ConsultationStatus.IN_PROGRESS) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Prescriptions can only be modified while consultation is in progress"
            );
        }
    }

    private PrescriptionResponse toPrescriptionResponse(
            Prescription prescription
    ) {
        List<PrescriptionItemResponse> items =
                itemRepository
                        .findByPrescriptionIdOrderByCreatedAtAsc(
                                prescription.getId()
                        )
                        .stream()
                        .map(this::toItemResponse)
                        .toList();

        return new PrescriptionResponse(
                prescription.getId(),
                prescription.getConsultationId(),
                prescription.getPrescribedByUserId(),
                prescription.getStatus(),
                prescription.getCreatedAt(),
                prescription.getUpdatedAt(),
                prescription.getFinalizedAt(),
                items
        );
    }

    private PrescriptionItemResponse toItemResponse(
            PrescriptionItem item
    ) {
        return new PrescriptionItemResponse(
                item.getId(),
                item.getPrescriptionId(),
                item.getMedicineName(),
                item.getStrength(),
                item.getDosage(),
                item.getRoute(),
                item.getFrequency(),
                item.getDurationDays(),
                item.getQuantity(),
                item.getInstructions(),
                item.getCreatedAt(),
                item.getUpdatedAt()
        );
    }
}