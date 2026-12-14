package com.riverwatch.forecast;

import com.riverwatch.alert.AlertEvaluator;
import com.riverwatch.alert.AlertEvaluator.Match;
import com.riverwatch.alert.AlertEvaluator.Rule;
import com.riverwatch.threshold.RainfallThreshold;
import com.riverwatch.threshold.RainfallThresholdRepository;
import com.riverwatch.user.Barangay;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

/** FR-021, FR-026: fetch and store forecast snapshots, and describe the latest one for the officer dashboard. */
@Service
public class ForecastService {
    public record HourPoint(Instant time, Double mm) {}
    public record RuleStatus(Long thresholdId, String name, String severity, double rainfallMm, int windowHours,
                             Double forecastMm, boolean reached, boolean active) {}
    public record View(boolean available, Instant fetchedAt, boolean stale, List<HourPoint> next24Hours,
                       List<RuleStatus> rules) {}

    private final OpenMeteoClient client;
    private final ForecastSnapshotRepository snapshots;
    private final RainfallThresholdRepository thresholds;

    public ForecastService(OpenMeteoClient client, ForecastSnapshotRepository snapshots,
                           RainfallThresholdRepository thresholds) {
        this.client = client;
        this.snapshots = snapshots;
        this.thresholds = thresholds;
    }

    public ForecastSnapshot refresh(Barangay b, Instant now) throws OpenMeteoClient.ForecastUnavailableException {
        OpenMeteoClient.Hourly h = client.fetch(b.getLatitude(), b.getLongitude());
        Instant start = h.times().get(0);
        Instant end = h.times().get(h.times().size() - 1).plusSeconds(3600);
        return snapshots.save(new ForecastSnapshot(b.getBarangayId(), now, start, end, new ArrayList<>(h.precipitationMm())));
    }

    public Optional<ForecastSnapshot> latest(Long barangayId) {
        return snapshots.findFirstByBarangayIdOrderByFetchedAtDesc(barangayId);
    }

    public static List<Instant> timesOf(ForecastSnapshot s) {
        List<Instant> out = new ArrayList<>();
        for (int i = 0; i < s.getHourlyPrecipMm().size(); i++) out.add(s.getPeriodStart().plusSeconds(3600L * i));
        return out;
    }

    public static Rule toRule(RainfallThreshold t) {
        return new Rule(t.getThresholdId(), t.getName(), t.getRainfallMm(), t.getWindowHours(), t.getSeverity());
    }

    public View view(Long barangayId, Instant now) {
        Optional<ForecastSnapshot> opt = latest(barangayId);
        List<RainfallThreshold> all = thresholds.findByBarangayIdOrderByRainfallMmAscNameAsc(barangayId);
        if (opt.isEmpty()) {
            return new View(false, null, true, List.of(), all.stream().map(t -> new RuleStatus(t.getThresholdId(),
                    t.getName(), t.getSeverity().name(), t.getRainfallMm().doubleValue(), t.getWindowHours(), null, false,
                    t.isActive())).toList());
        }
        ForecastSnapshot s = opt.get();
        List<Instant> times = timesOf(s);
        Instant from = AlertEvaluator.hourStart(now);
        List<HourPoint> next = new ArrayList<>();
        for (int i = 0; i < times.size() && next.size() < 24; i++) {
            if (!times.get(i).isBefore(from)) next.add(new HourPoint(times.get(i), s.getHourlyPrecipMm().get(i)));
        }
        List<RuleStatus> rules = new ArrayList<>();
        for (RainfallThreshold t : all) {
            Double total = AlertEvaluator.cumulative(times, s.getHourlyPrecipMm(), from, t.getWindowHours()).orElse(null);
            boolean reached = total != null && java.math.BigDecimal.valueOf(total).compareTo(t.getRainfallMm()) >= 0;
            rules.add(new RuleStatus(t.getThresholdId(), t.getName(), t.getSeverity().name(), t.getRainfallMm().doubleValue(),
                    t.getWindowHours(), total, reached, t.isActive()));
        }
        return new View(true, s.getFetchedAt(), AlertEvaluator.isStale(s.getFetchedAt(), now), next, rules);
    }

    @org.springframework.transaction.annotation.Transactional
    public int cleanup(Instant now) {
        return snapshots.deleteOlderThan(now.minusSeconds(7L * 24 * 3600));
    }

    /** Matches for the given snapshot, from active thresholds only. */
    public List<Match> evaluate(ForecastSnapshot s, List<RainfallThreshold> active, Instant now) {
        return AlertEvaluator.matches(active.stream().map(ForecastService::toRule).toList(), timesOf(s),
                s.getHourlyPrecipMm(), now);
    }
}
