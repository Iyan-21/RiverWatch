package com.riverwatch.alert;

import com.riverwatch.config.AppProperties;
import com.riverwatch.forecast.ForecastService;
import com.riverwatch.threshold.RainfallThreshold;
import com.riverwatch.threshold.RainfallThresholdRepository;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** FR-021: checks every barangay that has an active threshold every 30 minutes. One failure never stops the others. */
@Component
public class AlertScheduler {
    private static final Logger log = LoggerFactory.getLogger(AlertScheduler.class);

    private final AppProperties props;
    private final RainfallThresholdRepository thresholds;
    private final AlertService alertService;
    private final ForecastService forecasts;

    public AlertScheduler(AppProperties props, RainfallThresholdRepository thresholds, AlertService alertService,
                          ForecastService forecasts) {
        this.props = props;
        this.thresholds = thresholds;
        this.alertService = alertService;
        this.forecasts = forecasts;
    }

    @Scheduled(fixedDelay = 30 * 60 * 1000L, initialDelay = 60 * 1000L)
    public void checkAll() {
        if (!props.getForecast().isSchedulerEnabled()) return;
        Set<Long> ids = new LinkedHashSet<>();
        for (RainfallThreshold t : thresholds.findAll()) if (t.isActive()) ids.add(t.getBarangayId());
        for (Long id : ids) {
            try {
                var r = alertService.runCycle(id, null, Instant.now());
                log.info("Forecast check for barangay {}: {}", id, r.outcome());
            } catch (Exception e) {
                log.warn("Forecast check for barangay {} failed: {}", id, e.getMessage());
            }
        }
        try { forecasts.cleanup(Instant.now()); } catch (Exception e) { log.warn("Snapshot cleanup failed"); }
    }
}
