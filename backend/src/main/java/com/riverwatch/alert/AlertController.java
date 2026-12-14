package com.riverwatch.alert;

import com.riverwatch.auth.AuthUser;
import com.riverwatch.common.ApiException;
import com.riverwatch.household.Household;
import com.riverwatch.household.HouseholdRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

/** FR-027 to FR-029: alert history for officers (with delivery results) and for residents of the same barangay. */
@RestController
public class AlertController {
    public record AlertRow(Long alertId, String severity, String thresholdName, BigDecimal thresholdMm, int windowHours,
                           BigDecimal forecastRainfallMm, String status, Instant triggeredAt, long sent, long failed,
                           long pending, long total) {}
    public record DeliveryRow(Long deliveryId, String household, String status, int attempts, Instant sentAt, String error) {}
    public record AlertDetail(AlertRow alert, String message, List<DeliveryRow> deliveries) {}
    public record ResidentAlertRow(Long alertId, String severity, String message, BigDecimal forecastRainfallMm,
                                   int windowHours, Instant triggeredAt, boolean receivedOnTelegram) {}
    public record AlertPage<T>(List<T> items, int page, int size, long total) {}

    private final AlertRepository alerts;
    private final AlertDeliveryRepository deliveries;
    private final HouseholdRepository households;

    public AlertController(AlertRepository alerts, AlertDeliveryRepository deliveries, HouseholdRepository households) {
        this.alerts = alerts;
        this.deliveries = deliveries;
        this.households = households;
    }

    @GetMapping("/api/v1/officer/alerts")
    @Transactional(readOnly = true)
    public AlertPage<AlertRow> officerList(@AuthenticationPrincipal AuthUser me,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "50") int size) {
        int n = Math.max(1, Math.min(size, 100));
        Page<Alert> result = alerts.findByBarangayId(me.barangayId(), PageRequest.of(Math.max(0, page), n,
                Sort.by("triggeredAt").descending()));
        return new AlertPage<>(result.getContent().stream().map(this::row).toList(), result.getNumber(),
                result.getSize(), result.getTotalElements());
    }

    @GetMapping("/api/v1/officer/alerts/{id}")
    @Transactional(readOnly = true)
    public AlertDetail officerDetail(@AuthenticationPrincipal AuthUser me, @PathVariable Long id) {
        Alert a = alerts.findByAlertIdAndBarangayId(id, me.barangayId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Alert not found."));
        List<DeliveryRow> rows = deliveries.findByAlertIdOrderByDeliveryIdAsc(id).stream().map(d -> {
            String name = d.getHouseholdId() == null ? "(removed household)"
                    : households.findById(d.getHouseholdId()).map(Household::getHouseholdName).orElse("(removed household)");
            return new DeliveryRow(d.getDeliveryId(), name, d.getStatus(), d.getAttemptCount(), d.getSentAt(), d.getErrorMessage());
        }).toList();
        return new AlertDetail(row(a), a.getMessage(), rows);
    }

    @GetMapping("/api/v1/resident/alerts")
    @Transactional(readOnly = true)
    public AlertPage<ResidentAlertRow> residentList(@AuthenticationPrincipal AuthUser me,
                                                    @RequestParam(defaultValue = "0") int page,
                                                    @RequestParam(defaultValue = "50") int size) {
        int n = Math.max(1, Math.min(size, 100));
        Page<Alert> result = alerts.findByBarangayIdAndTriggeredAtAfter(me.barangayId(),
                Instant.now().minus(java.time.Duration.ofDays(30)), PageRequest.of(Math.max(0, page), n,
                        Sort.by("triggeredAt").descending())); // FR-057: last 30 days
        List<Alert> list = result.getContent();
        Map<Long, Boolean> received = new HashMap<>();
        households.findByUserId(me.userId()).ifPresent(h -> {
            List<Long> ids = list.stream().map(Alert::getAlertId).toList();
            if (!ids.isEmpty()) {
                for (AlertDelivery d : deliveries.findByAlertIdInAndHouseholdId(ids, h.getHouseholdId())) {
                    if ("SENT".equals(d.getStatus())) received.put(d.getAlertId(), true);
                }
            }
        });
        List<ResidentAlertRow> rows = list.stream().map(a -> new ResidentAlertRow(a.getAlertId(), a.getSeverity().name(), a.getMessage(),
                a.getForecastRainfallMm(), a.getWindowHours(), a.getTriggeredAt(),
                received.getOrDefault(a.getAlertId(), false))).toList();
        return new AlertPage<>(rows, result.getNumber(), result.getSize(), result.getTotalElements());
    }

    private AlertRow row(Alert a) {
        long sent = deliveries.countByAlertIdAndStatus(a.getAlertId(), "SENT");
        long failed = deliveries.countByAlertIdAndStatus(a.getAlertId(), "FAILED");
        long pending = deliveries.countByAlertIdAndStatus(a.getAlertId(), "PENDING");
        return new AlertRow(a.getAlertId(), a.getSeverity().name(), a.getThresholdName(), a.getThresholdMm(),
                a.getWindowHours(), a.getForecastRainfallMm(), a.getStatus(), a.getTriggeredAt(), sent, failed, pending,
                sent + failed + pending);
    }
}
