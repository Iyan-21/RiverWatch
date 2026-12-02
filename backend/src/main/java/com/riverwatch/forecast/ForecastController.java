package com.riverwatch.forecast;

import com.riverwatch.alert.Alert;
import com.riverwatch.alert.AlertService;
import com.riverwatch.auth.AuthUser;
import com.riverwatch.common.ApiException;
import com.riverwatch.household.HouseholdRepository;
import com.riverwatch.forecast.OpenMeteoClient.ForecastUnavailableException;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** FR-026: the officer's rainfall forecast panel and a manual "Check now" (at most once every 30 seconds). */
@RestController
@RequestMapping("/api/v1/officer/forecast")
public class ForecastController {
    public record CheckResponse(String outcome, Long alertId, String severity, int recipients, ForecastService.View forecast) {}
    public record ForecastResponse(ForecastService.View forecast, long recipients) {}

    private final ForecastService forecasts;
    private final AlertService alertService;
    private final HouseholdRepository households;
    private final ConcurrentHashMap<Long, Instant> lastManual = new ConcurrentHashMap<>();

    public ForecastController(ForecastService forecasts, AlertService alertService, HouseholdRepository households) {
        this.forecasts = forecasts;
        this.alertService = alertService;
        this.households = households;
    }

    @GetMapping
    public ForecastResponse get(@AuthenticationPrincipal AuthUser me) {
        return new ForecastResponse(forecasts.view(me.barangayId(), Instant.now()), households.countRecipients(me.barangayId()));
    }

    @PostMapping("/check")
    public CheckResponse check(@AuthenticationPrincipal AuthUser me) {
        Instant now = Instant.now();
        Instant prev = lastManual.get(me.barangayId());
        if (prev != null && prev.plusSeconds(30).isAfter(now)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "A check was just run. Please wait 30 seconds.");
        }
        lastManual.put(me.barangayId(), now);
        try {
            AlertService.CycleResult r = alertService.runCycle(me.barangayId(), me.userId(), now);
            Alert a = r.alert();
            return new CheckResponse(r.outcome().name(), a == null ? null : a.getAlertId(),
                    a == null ? null : a.getSeverity().name(), r.recipients(), forecasts.view(me.barangayId(), now));
        } catch (ForecastUnavailableException e) {
            throw new ApiException(HttpStatus.BAD_GATEWAY,
                    "The weather service could not be reached. The last saved forecast is still shown. Try again later.");
        }
    }
}
