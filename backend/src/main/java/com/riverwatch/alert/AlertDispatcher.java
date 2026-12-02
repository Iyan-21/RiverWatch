package com.riverwatch.alert;

import com.riverwatch.household.Household;
import com.riverwatch.household.HouseholdRepository;
import com.riverwatch.telegram.TelegramClient;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * FR-025, FR-027: sends pending Telegram deliveries. Because the queue lives in the database, a restart never loses
 * an alert. A failed send is tried again after 1 minute, up to 3 attempts in total, then marked FAILED.
 */
@Component
public class AlertDispatcher {
    private static final Logger log = LoggerFactory.getLogger(AlertDispatcher.class);
    static final int MAX_ATTEMPTS = 3;
    static final Duration RETRY_AFTER = Duration.ofMinutes(1);

    private final AlertDeliveryRepository deliveries;
    private final AlertRepository alerts;
    private final HouseholdRepository households;
    private final TelegramClient telegram;
    private final AtomicBoolean running = new AtomicBoolean(false);

    public AlertDispatcher(AlertDeliveryRepository deliveries, AlertRepository alerts, HouseholdRepository households,
                           TelegramClient telegram) {
        this.deliveries = deliveries;
        this.alerts = alerts;
        this.households = households;
        this.telegram = telegram;
    }

    @Scheduled(fixedDelay = 15000, initialDelay = 15000)
    public void sweep() {
        if (!running.compareAndSet(false, true)) return;
        try {
            sweepOnce(Instant.now());
        } catch (Exception e) {
            log.warn("Dispatch sweep failed: {}", e.getClass().getSimpleName());
        } finally {
            running.set(false);
        }
    }

    void sweepOnce(Instant now) {
        for (AlertDelivery d : deliveries.findByStatus("PENDING")) {
            if (d.getLastAttemptAt() != null && d.getLastAttemptAt().plus(RETRY_AFTER).isAfter(now)) continue;
            Alert alert = alerts.findById(d.getAlertId()).orElse(null);
            if (alert == null) continue;
            Household h = d.getHouseholdId() == null ? null : households.findById(d.getHouseholdId()).orElse(null);
            d.setAttemptCount(d.getAttemptCount() + 1);
            d.setLastAttemptAt(now);
            if (h == null || h.getTelegramChatId() == null || !h.isNotifyEnabled()) {
                d.setStatus("FAILED");
                d.setErrorMessage("Household is no longer linked to Telegram");
            } else {
                TelegramClient.SendResult r = telegram.send(h.getTelegramChatId(), alert.getMessage());
                if (r.ok()) {
                    d.setStatus("SENT");
                    d.setSentAt(Instant.now());
                    d.setErrorMessage(null);
                } else {
                    d.setErrorMessage(r.error());
                    if (r.permanent() || d.getAttemptCount() >= MAX_ATTEMPTS) d.setStatus("FAILED");
                }
                pause();
            }
            deliveries.save(d);
        }
        closeFinishedAlerts();
    }

    /** An alert is COMPLETED when nothing is pending and at least one delivery worked, otherwise FAILED. */
    void closeFinishedAlerts() {
        for (Alert a : alerts.findByStatus("DISPATCHING")) {
            if (deliveries.countByAlertIdAndStatus(a.getAlertId(), "PENDING") > 0) continue;
            long sent = deliveries.countByAlertIdAndStatus(a.getAlertId(), "SENT");
            long total = deliveries.countByAlertId(a.getAlertId());
            a.setStatus(total == 0 || sent > 0 ? "COMPLETED" : "FAILED");
            alerts.save(a);
        }
    }

    /** Telegram allows about 30 messages per second; stay well under that. */
    private void pause() {
        try { Thread.sleep(50); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }
}
