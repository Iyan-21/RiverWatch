package com.riverwatch.threshold;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "rainfall_threshold")
public class RainfallThreshold {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "threshold_id")
    private Long thresholdId;

    @Column(name = "barangay_id", nullable = false)
    private Long barangayId;

    @Column(name = "created_by")
    private Long createdBy;

    @Column(nullable = false)
    private String name;

    @Column(name = "rainfall_mm", nullable = false, precision = 6, scale = 1)
    private BigDecimal rainfallMm;

    @Column(name = "window_hours", nullable = false)
    private int windowHours;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Severity severity;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected RainfallThreshold() {}

    public RainfallThreshold(Long barangayId, Long createdBy) {
        this.barangayId = barangayId;
        this.createdBy = createdBy;
    }

    public Long getThresholdId() { return thresholdId; }
    public Long getBarangayId() { return barangayId; }
    public Long getCreatedBy() { return createdBy; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public BigDecimal getRainfallMm() { return rainfallMm; }
    public void setRainfallMm(BigDecimal v) { this.rainfallMm = v; }
    public int getWindowHours() { return windowHours; }
    public void setWindowHours(int v) { this.windowHours = v; }
    public Severity getSeverity() { return severity; }
    public void setSeverity(Severity v) { this.severity = v; }
    public boolean isActive() { return active; }
    public void setActive(boolean v) { this.active = v; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void touch() { this.updatedAt = Instant.now(); }
}
