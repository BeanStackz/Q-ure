package com.beanstack.qure.doctor.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "doctor_profiles")
public class DoctorProfile {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false, unique = true)
    private UUID userId;

    @Column(name = "display_name", nullable = false, length = 150)
    private String displayName;

    @Column(nullable = false, length = 150)
    private String specialization;

    @Column(nullable = false, length = 500)
    private String qualifications;

    @Column(name = "experience_years", nullable = false)
    private Integer experienceYears;

    @Column(columnDefinition = "TEXT")
    private String bio;

    @Column(length = 150)
    private String department;

    @Column(name = "consultation_fee", nullable = false, precision = 10, scale = 2)
    private BigDecimal consultationFee;

    @Column(name = "clinic_address", columnDefinition = "TEXT")
    private String clinicAddress;

    @Enumerated(EnumType.STRING)
    @Column(name = "profile_status", nullable = false, length = 30)
    private DoctorProfileStatus profileStatus;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected DoctorProfile() {
    }

    public DoctorProfile(UUID userId, String displayName,
                         String specialization, String qualifications,
                         Integer experienceYears, String bio,
                         String department, BigDecimal consultationFee,
                         String clinicAddress) {

        this.userId = userId;
        this.displayName = displayName;
        this.specialization = specialization;
        this.qualifications = qualifications;
        this.experienceYears = experienceYears;
        this.bio = bio;
        this.department = department;
        this.consultationFee = consultationFee;
        this.clinicAddress = clinicAddress;
        this.profileStatus = DoctorProfileStatus.PENDING;
    }

    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }

        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    public void updateProfessionalDetails(
            String displayName,
            String specialization,
            String qualifications,
            Integer experienceYears,
            String bio,
            String department,
            BigDecimal consultationFee,
            String clinicAddress) {

        this.displayName = displayName;
        this.specialization = specialization;
        this.qualifications = qualifications;
        this.experienceYears = experienceYears;
        this.bio = bio;
        this.department = department;
        this.consultationFee = consultationFee;
        this.clinicAddress = clinicAddress;

        // Changes require approval before appearing in the public directory.
        this.profileStatus = DoctorProfileStatus.PENDING;
    }

    public void approve() {
        this.profileStatus = DoctorProfileStatus.APPROVED;
    }

    public void reject() {
        this.profileStatus = DoctorProfileStatus.REJECTED;
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getSpecialization() {
        return specialization;
    }

    public String getQualifications() {
        return qualifications;
    }

    public Integer getExperienceYears() {
        return experienceYears;
    }

    public String getBio() {
        return bio;
    }

    public String getDepartment() {
        return department;
    }

    public BigDecimal getConsultationFee() {
        return consultationFee;
    }

    public String getClinicAddress() {
        return clinicAddress;
    }

    public DoctorProfileStatus getProfileStatus() {
        return profileStatus;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void updateDoctorDetails(
            String displayName,
            String specialization,
            String qualifications,
            Integer experienceYears,
            String bio,
            String department,
            String clinicAddress) {

        this.displayName = displayName;
        this.specialization = specialization;
        this.qualifications = qualifications;
        this.experienceYears = experienceYears;
        this.bio = bio;
        this.department = department;
        this.clinicAddress = clinicAddress;

        this.profileStatus = DoctorProfileStatus.PENDING;
    }
}