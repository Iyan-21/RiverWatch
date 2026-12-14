package com.riverwatch.alert;

import static org.junit.jupiter.api.Assertions.*;

import com.riverwatch.alert.AlertEvaluator.LastAlert;
import com.riverwatch.alert.AlertEvaluator.Match;
import com.riverwatch.alert.AlertEvaluator.Rule;
import com.riverwatch.threshold.Severity;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Business rules for FR-021 (compare), FR-022 (highest severity) and FR-023 (cooldown). */
class AlertEvaluatorTest {
    private final Instant now = Instant.parse("2026-12-02T10:30:00Z");
    private final Instant h0 = AlertEvaluator.hourStart(now);
    private final List<Instant> times = new ArrayList<>();
    private final List<Double> mm = new ArrayList<>();

    private final Rule advisory = rule(1L, "30.0", 6, Severity.ADVISORY);
    private final Rule warning = rule(2L, "60.0", 6, Severity.WARNING);
    private final Rule critical = rule(3L, "100.0", 6, Severity.CRITICAL);

    AlertEvaluatorTest() {
        for (int i = 0; i < 48; i++) {
            times.add(h0.plus(Duration.ofHours(i)));
            mm.add(i < 6 ? 12.0 : 0.0); // 12 mm in each of the next 6 hours = 72 mm
        }
    }

    private static Rule rule(Long id, String mm, int hours, Severity s) {
        return new Rule(id, "r" + id, new BigDecimal(mm), hours, s);
    }

    @Test
    void sumsOnlyTheHoursInsideTheWindow() {
        assertEquals(72.0, AlertEvaluator.cumulative(times, mm, h0, 6).orElseThrow());
        assertEquals(36.0, AlertEvaluator.cumulative(times, mm, h0, 3).orElseThrow());
    }

    @Test
    void windowLongerThanTheForecastIsNotEvaluated() {
        assertTrue(AlertEvaluator.cumulative(times, mm, h0, 72).isEmpty());
    }

    @Test
    void reachesAdvisoryAndWarningButNotCritical() {
        List<Match> m = AlertEvaluator.matches(List.of(advisory, warning, critical), times, mm, now);
        assertEquals(2, m.size());
        assertEquals(Severity.WARNING, AlertEvaluator.pickWorst(m).orElseThrow().rule().severity());
    }

    @Test
    void exactlyEqualFiresAndJustBelowDoesNot() {
        assertEquals(1, AlertEvaluator.matches(List.of(rule(4L, "72.0", 6, Severity.WARNING)), times, mm, now).size());
        assertTrue(AlertEvaluator.matches(List.of(rule(5L, "72.1", 6, Severity.WARNING)), times, mm, now).isEmpty());
    }

    @Test
    void noMatchMeansNoAlert() {
        assertTrue(AlertEvaluator.pickWorst(List.of()).isEmpty());
    }

    @Test
    void cooldownSuppressesSameOrLowerSeverityWithinThreeHours() {
        Match w = new Match(warning, 72.0);
        assertTrue(AlertEvaluator.shouldFire(w, null, now));
        assertFalse(AlertEvaluator.shouldFire(w, new LastAlert(Severity.WARNING, now.minus(Duration.ofHours(1))), now));
        assertFalse(AlertEvaluator.shouldFire(w, new LastAlert(Severity.CRITICAL, now.minus(Duration.ofHours(1))), now));
    }

    @Test
    void higherSeverityOverridesCooldownAndCooldownExpiresAfterThreeHours() {
        Match w = new Match(warning, 72.0);
        assertTrue(AlertEvaluator.shouldFire(w, new LastAlert(Severity.ADVISORY, now.minus(Duration.ofHours(1))), now));
        assertTrue(AlertEvaluator.shouldFire(w, new LastAlert(Severity.WARNING, now.minus(Duration.ofHours(3))), now));
    }

    @Test
    void forecastOlderThanTwoHoursIsStale() {
        assertTrue(AlertEvaluator.isStale(now.minus(Duration.ofMinutes(121)), now));
        assertFalse(AlertEvaluator.isStale(now.minus(Duration.ofMinutes(119)), now));
        assertTrue(AlertEvaluator.isStale(null, now));
    }
}
