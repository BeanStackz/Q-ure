package com.beanstack.qure.consultation.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "consultation_vitals")
public class ConsultationVitals {

    @Id
    private UUID id;

    @Column(name = "consultation_id", nullable = false, unique = true)
    private UUID consultationId;

    @Column(name = "recorded_by_user_id", nullable = false)
    private UUID recordedByUserId;

    @Column(name = "systolic_bp")
    private Integer systolicBp;

    @Column(name = "diastolic_bp")
    private Integer diastolicBp;

    @Column(name = "heart_rate")
    private Integer heartRate;

    @Column(name = "temperature_celsius", precision = 5, scale = 2)
    private BigDecimal temperatureCelsius;

    @Column(name = "respiratory_rate")
    private Integer respiratoryRate;

    @Column(name = "oxygen_saturation", precision = 5, scale = 2)
    private BigDecimal oxygenSaturation;

    @Column(name = "height_cm", precision = 6, scale = 2)
    private BigDecimal heightCm;

    @Column(name = "weight_kg", precision = 6, scale = 2)
    private BigDecimal weightKg;

    @Column(precision = 5, scale = 2)
    private BigDecimal bmi;

    @Column(name = "recorded_at", nullable = false, updatable = false)
    private Instant recordedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ConsultationVitals() {
    }

    public ConsultationVitals(
            UUID consultationId,
            UUID recordedByUserId,
            Integer systolicBp,
            Integer diastolicBp,
            Integer heartRate,
            BigDecimal temperatureCelsius,
            Integer respiratoryRate,
            BigDecimal oxygenSaturation,
            BigDecimal heightCm,
            BigDecimal weightKg
    ) {
        this.consultationId = consultationId;
        this.recordedByUserId = recordedByUserId;
        updateMeasurements(
                systolicBp,
                diastolicBp,
                heartRate,
                temperatureCelsius,
                respiratoryRate,
                oxygenSaturation,
                heightCm,
                weightKg
        );
    }

    public void updateMeasurements(
            Integer systolicBp,
            Integer diastolicBp,
            Integer heartRate,
            BigDecimal temperatureCelsius,
            Integer respiratoryRate,
            BigDecimal oxygenSaturation,
            BigDecimal heightCm,
            BigDecimal weightKg
    ) {
        validateBloodPressure(systolicBp, diastolicBp);

        this.systolicBp = systolicBp;
        this.diastolicBp = diastolicBp;
        this.heartRate = heartRate;
        this.temperatureCelsius = temperatureCelsius;
        this.respiratoryRate = respiratoryRate;
        this.oxygenSaturation = oxygenSaturation;
        this.heightCm = heightCm;
        this.weightKg = weightKg;
        this.bmi = calculateBmi(heightCm, weightKg);
    }

    private void validateBloodPressure(
            Integer systolic,
            Integer diastolic
    ) {
        if ((systolic == null) != (diastolic == null)) {
            throw new IllegalArgumentException(
                    "Systolic and diastolic blood pressure must be provided together"
            );
        }

        if (systolic != null && systolic <= diastolic) {
            throw new IllegalArgumentException(
                    "Systolic pressure must be greater than diastolic pressure"
            );
        }
    }

    private BigDecimal calculateBmi(
            BigDecimal heightCm,
            BigDecimal weightKg
    ) {
        if (heightCm == null && weightKg == null) {
            return null;
        }

        if (heightCm == null || weightKg == null) {
            throw new IllegalArgumentException(
                    "Height and weight must be provided together"
            );
        }

        BigDecimal heightMeters = heightCm.divide(
                BigDecimal.valueOf(100),
                4,
                RoundingMode.HALF_UP
        );

        return weightKg.divide(
                heightMeters.multiply(heightMeters),
                2,
                RoundingMode.HALF_UP
        );
    }

    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }

        Instant now = Instant.now();
        recordedAt = now;
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getConsultationId() {
        return consultationId;
    }

    public UUID getRecordedByUserId() {
        return recordedByUserId;
    }

    public Integer getSystolicBp() {
        return systolicBp;
    }

    public Integer getDiastolicBp() {
        return diastolicBp;
    }

    public Integer getHeartRate() {
        return heartRate;
    }

    public BigDecimal getTemperatureCelsius() {
        return temperatureCelsius;
    }

    public Integer getRespiratoryRate() {
        return respiratoryRate;
    }

    public BigDecimal getOxygenSaturation() {
        return oxygenSaturation;
    }

    public BigDecimal getHeightCm() {
        return heightCm;
    }

    public BigDecimal getWeightKg() {
        return weightKg;
    }

    public BigDecimal getBmi() {
        return bmi;
    }

    public Instant getRecordedAt() {
        return recordedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}