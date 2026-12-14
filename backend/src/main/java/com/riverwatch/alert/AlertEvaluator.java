package com.riverwatch.alert;

import com.riverwatch.threshold.Severity;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The business rules of the alert pipeline, kept free of Spring and the database so they can be unit tested.
 * FR-021 (compare forecast with thresholds), FR-022 (highest severity wins), FR-023 (cooldown).
 */
public final class AlertEvaluator {
    public static final Duration COOLDOWN = Duration.ofHours(3);
    public static final Duration STALE_AFTER = Duration.ofHours(2);

    private AlertEvaluator() {}

    /** A threshold reduced to the values the evaluator needs. */
    public record Rule(Long thresholdId, String name, BigDecimal rainfallMm, int windowHours, Severity severity) {}

    /** One threshold that the forecast reaches or passes. */
    public record Match(Rule rule, double forecastMm) {}

    /** The most recent alert for the barangay, used by the cooldown rule. */
    public record LastAlert(Severity severity, Instant triggeredAt) {}

    /** The start of the current hour in UTC; forecast windows count forward from here. */
    public static Instant hourStart(Instant now) {
        return now.truncatedTo(java.time.temporal.ChronoUnit.HOURS);
    }

    /**
     * Total forecast rain (mm) in the hours [from, from + windowHours). Missing values count as 0.
     * A window is only valid when the forecast covers all of its hours.
     */
    public static Optional<Double> cumulative(List<Instant> times, List<Double> mm, Instant from, int windowHours) {
        double sum = 0;
        int covered = 0;
        Instant end = from.plus(Duration.ofHours(windowHours));
        for (int i = 0; i < times.size() && i < mm.size(); i++) {
            Instant t = times.get(i);
            if (!t.isBefore(from) && t.isBefore(end)) {
                covered++;
                if (mm.get(i) != null) sum += mm.get(i);
            }
        }
        if (covered < windowHours) return Optional.empty();
        return Optional.of(Math.round(sum * 10.0) / 10.0);
    }

    /** Every rule that the forecast reaches (>= threshold). Inactive rules must be removed before calling. */
    public static List<Match> matches(List<Rule> rules, List<Instant> times, List<Double> mm, Instant now) {
        Instant from = hourStart(now);
        List<Match> out = new ArrayList<>();
        for (Rule r : rules) {
            cumulative(times, mm, from, r.windowHours()).ifPresent(total -> {
                if (BigDecimal.valueOf(total).compareTo(r.rainfallMm()) >= 0) out.add(new Match(r, total));
            });
        }
        return out;
    }

    /** FR-022: one alert per cycle - the highest severity, then the highest rainfall threshold. */
    public static Optional<Match> pickWorst(List<Match> matches) {
        return matches.stream().max((a, b) -> {
            int bySeverity = Integer.compare(a.rule().severity().rank(), b.rule().severity().rank());
            return bySeverity != 0 ? bySeverity : a.rule().rainfallMm().compareTo(b.rule().rainfallMm());
        });
    }

    /**
     * FR-023: no new alert within 3 hours of the last one, unless the new one is more severe.
     */
    public static boolean shouldFire(Match match, LastAlert last, Instant now) {
        if (last == null) return true;
        boolean cooledDown = !last.triggeredAt().plus(COOLDOWN).isAfter(now);
        return cooledDown || match.rule().severity().rank() > last.severity().rank();
    }

    public static boolean isStale(Instant fetchedAt, Instant now) {
        return fetchedAt == null || Duration.between(fetchedAt, now).compareTo(STALE_AFTER) > 0;
    }
}
