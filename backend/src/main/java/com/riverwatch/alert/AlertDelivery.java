package com.riverwatch.alert;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "alert_delivery")
public class AlertDelivery {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "delivery_id")
    private Long deliveryId;

    @Column(name = "alert_id", nullable = false)
    private Long alertId;

    @Column(name = "household_id")
    private Long householdId;

    @Column(nullable = false)
    private String channel = "TELEGRAM";

    @Column(nullable = false)
    private String status = "PENDING";

    @Column(name = "attempt_count", nullable = false)
    private int attemptCount;

    @Column(name = "last_attempt_at")
    private Instant lastAttemptAt;

    @Column(name = "sent_at")
    private Instant sentAt;

    @Column(name = "error_message")
    private String errorMessage;

    protected AlertDelivery() {}
    public AlertDelivery(Long alertId, Long householdId) { this.alertId = alertId; this.householdId = householdId; }

    public Long getDeliveryId() { return deliveryId; }
    public Long getAlertId() { return alertId; }
    public Long getHouseholdId() { return householdId; }
    public String getChannel() { return channel; }
    public String getStatus() { return status; }
    public void setStatus(String s) { this.status = s; }
    public int getAttemptCount() { return attemptCount; }
    public void setAttemptCount(int n) { this.attemptCount = n; }
    public Instant getLastAttemptAt() { return lastAttemptAt; }
    public void setLastAttemptAt(Instant t) { this.lastAttemptAt = t; }
    public Instant getSentAt() { return sentAt; }
    public void setSentAt(Instant t) { this.sentAt = t; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String m) { this.errorMessage = m; }
}
