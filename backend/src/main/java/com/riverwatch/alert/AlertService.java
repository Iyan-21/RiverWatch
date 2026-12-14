package com.riverwatch.alert;

import com.riverwatch.alert.AlertEvaluator.Match;
import com.riverwatch.common.ApiException;
import com.riverwatch.common.AuditService;
import com.riverwatch.forecast.ForecastService;
import com.riverwatch.forecast.ForecastSnapshot;
import com.riverwatch.forecast.OpenMeteoClient.ForecastUnavailableException;
import com.riverwatch.household.Household;
import com.riverwatch.household.HouseholdRepository;
import com.riverwatch.threshold.RainfallThreshold;
import com.riverwatch.threshold.RainfallThresholdRepository;
import com.riverwatch.user.Barangay;
import com.riverwatch.user.BarangayRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** FR-021 to FR-024: one forecast check for one barangay - fetch, compare, decide, create the alert and its deliveries. */
@Service
public class AlertService {
    private static final Logger log = LoggerFactory.getLogger(AlertService.class);

    public enum Outcome { ALERT_CREATED, BELOW_THRESHOLD, COOLDOWN, NO_ACTIVE_THRESHOLDS }

    public record CycleResult(Outcome outcome, Alert alert, int recipients) {}

    private final ForecastService forecasts;
    private final RainfallThresholdRepository thresholds;
    private final AlertRepository alerts;
    private final AlertDeliveryRepository deliveries;
    private final HouseholdRepository households;
    private final BarangayRepository barangays;
    private final AuditService audit;
    private final TransactionTemplate tx;
    private final ReentrantLock lock = new ReentrantLock();

    public AlertService(ForecastService forecasts, RainfallThresholdRepository thresholds, AlertRepository alerts,
                        AlertDeliveryRepository deliveries, HouseholdRepository households,
                        BarangayRepository barangays, AuditService audit, TransactionTemplate tx) {
        this.forecasts = forecasts;
        this.thresholds = thresholds;
        this.alerts = alerts;
        this.deliveries = deliveries;
        this.households = households;
        this.barangays = barangays;
        this.audit = audit;
        this.tx = tx;
    }

    /**
     * Runs one cycle. The lock keeps the scheduled run and an officer's "Check now" from creating two alerts at once.
     * The forecast request is made outside any database transaction.
     */
    public CycleResult runCycle(Long barangayId, Long actingUserId, Instant now) throws ForecastUnavailableException {
        lock.lock();
        try {
            Barangay b = barangays.findById(barangayId)
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Barangay not found."));
            List<RainfallThreshold> active = thresholds.findByBarangayIdAndActiveTrue(barangayId);
            if (active.isEmpty()) return new CycleResult(Outcome.NO_ACTIVE_THRESHOLDS, null, 0);
            if (b.getLatitude() == null || b.getLongitude() == null) {
                throw new ForecastUnavailableException("This barangay has no map coordinates yet.");
            }

            ForecastSnapshot snap = forecasts.refresh(b, now);
            List<Match> matches = forecasts.evaluate(snap, active, now);
            var worst = AlertEvaluator.pickWorst(matches);
            if (worst.isEmpty()) return new CycleResult(Outcome.BELOW_THRESHOLD, null, 0);

            Match m = worst.get();
            AlertEvaluator.LastAlert last = alerts.findFirstByBarangayIdOrderByTriggeredAtDesc(barangayId)
                    .map(a -> new AlertEvaluator.LastAlert(a.getSeverity(), a.getTriggeredAt())).orElse(null);
            if (!AlertEvaluator.shouldFire(m, last, now)) return new CycleResult(Outcome.COOLDOWN, null, 0);

            BigDecimal forecastMm = BigDecimal.valueOf(m.forecastMm()).setScale(1, RoundingMode.HALF_UP);
            String text = AlertMessageBuilder.build(m.rule().severity(), b.getName(), m.forecastMm(),
                    m.rule().rainfallMm(), m.rule().windowHours(), now);

            CycleResult result = tx.execute(status -> {
                Alert a = alerts.save(new Alert(barangayId, m.rule().thresholdId(), snap.getSnapshotId(), m.rule().name(),
                        m.rule().rainfallMm(), m.rule().windowHours(), m.rule().severity(), forecastMm, text, now));
                List<Household> recipients = households.findRecipients(barangayId);
                deliveries.saveAll(recipients.stream().map(h -> new AlertDelivery(a.getAlertId(), h.getHouseholdId())).toList());
                if (recipients.isEmpty()) a.setStatus("COMPLETED");
                return new CycleResult(Outcome.ALERT_CREATED, alerts.save(a), recipients.size());
            });
            audit.record(actingUserId, "ALERT_TRIGGERED", m.rule().severity() + " " + m.forecastMm() + " mm / "
                    + m.rule().windowHours() + " h, " + result.recipients() + " recipient(s)");
            log.info("Alert {} created for barangay {} ({} recipients)", result.alert().getAlertId(), barangayId,
                    result.recipients());
            return result;
        } finally {
            lock.unlock();
        }
    }
}
