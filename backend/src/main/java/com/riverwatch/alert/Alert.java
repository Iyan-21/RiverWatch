package com.riverwatch.alert;

import com.riverwatch.threshold.Severity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "alert")
public class Alert {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "alert_id")
    private Long alertId;

    @Column(name = "barangay_id", nullable = false)
    private Long barangayId;

    @Column(name = "threshold_id")
    private Long thresholdId;

    @Column(name = "snapshot_id")
    private Long snapshotId;

    @Column(name = "threshold_name", nullable = false)
    private String thresholdName;

    @Column(name = "threshold_mm", nullable = false, precision = 6, scale = 1)
    private BigDecimal thresholdMm;

    @Column(name = "window_hours", nullable = false)
    private int windowHours;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Severity severity;

    @Column(name = "forecast_rainfall_mm", nullable = false, precision = 6, scale = 1)
    private BigDecimal forecastRainfallMm;

    @Column(nullable = false, columnDefinition = "text")
    private String message;

    @Column(nullable = false)
    private String status = "DISPATCHING";

    @Column(name = "triggered_at", nullable = false)
    private Instant triggeredAt;

    protected Alert() {}

    public Alert(Long barangayId, Long thresholdId, Long snapshotId, String thresholdName, BigDecimal thresholdMm,
                 int windowHours, Severity severity, BigDecimal forecastMm, String message, Instant triggeredAt) {
        this.barangayId = barangayId;
        this.thresholdId = thresholdId;
        this.snapshotId = snapshotId;
        this.thresholdName = thresholdName;
        this.thresholdMm = thresholdMm;
        this.windowHours = windowHours;
        this.severity = severity;
        this.forecastRainfallMm = forecastMm;
        this.message = message;
        this.triggeredAt = triggeredAt;
    }

    public Long getAlertId() { return alertId; }
    public Long getBarangayId() { return barangayId; }
    public Long getThresholdId() { return thresholdId; }
    public Long getSnapshotId() { return snapshotId; }
    public String getThresholdName() { return thresholdName; }
    public BigDecimal getThresholdMm() { return thresholdMm; }
    public int getWindowHours() { return windowHours; }
    public Severity getSeverity() { return severity; }
    public BigDecimal getForecastRainfallMm() { return forecastRainfallMm; }
    public String getMessage() { return message; }
    public String getStatus() { return status; }
    public void setStatus(String s) { this.status = s; }
    public Instant getTriggeredAt() { return triggeredAt; }
}
