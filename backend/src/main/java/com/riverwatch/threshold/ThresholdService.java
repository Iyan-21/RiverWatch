package com.riverwatch.threshold;

import com.riverwatch.auth.AuthUser;
import com.riverwatch.common.ApiException;
import com.riverwatch.common.AuditService;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** FR-008 to FR-011. Every method works only on the calling officer's own barangay. */
@Service
public class ThresholdService {
    private static final int MAX_PER_BARANGAY = 20;

    private final RainfallThresholdRepository repo;
    private final AuditService audit;

    public ThresholdService(RainfallThresholdRepository repo, AuditService audit) {
        this.repo = repo;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<ThresholdResponse> list(AuthUser me) {
        return repo.findByBarangayIdOrderByRainfallMmAscNameAsc(me.barangayId()).stream()
                .map(ThresholdResponse::of).toList();
    }

    @Transactional
    public ThresholdResponse create(AuthUser me, ThresholdRequest req) {
        String name = req.name().trim();
        if (repo.countByBarangayId(me.barangayId()) >= MAX_PER_BARANGAY) {
            throw new ApiException(HttpStatus.CONFLICT, "A barangay can have at most " + MAX_PER_BARANGAY + " thresholds.");
        }
        if (repo.existsByBarangayIdAndNameIgnoreCase(me.barangayId(), name)) throw duplicateName();
        RainfallThreshold t = new RainfallThreshold(me.barangayId(), me.userId());
        apply(t, req, name);
        t = repo.save(t);
        audit.record(me.userId(), "THRESHOLD_CREATED", describe(t));
        return ThresholdResponse.of(t);
    }

    /** FR-009: edit, deactivate and reactivate. The forecast cycle reads thresholds fresh each time. */
    @Transactional
    public ThresholdResponse update(AuthUser me, Long id, ThresholdRequest req) {
        RainfallThreshold t = own(me, id);
        String name = req.name().trim();
        if (repo.existsByBarangayIdAndNameIgnoreCaseAndThresholdIdNot(me.barangayId(), name, id)) throw duplicateName();
        boolean wasActive = t.isActive();
        apply(t, req, name);
        t = repo.save(t);
        String action = wasActive != t.isActive() ? (t.isActive() ? "THRESHOLD_ACTIVATED" : "THRESHOLD_DEACTIVATED")
                : "THRESHOLD_UPDATED";
        audit.record(me.userId(), action, describe(t));
        return ThresholdResponse.of(t);
    }

    @Transactional
    public void delete(AuthUser me, Long id) {
        RainfallThreshold t = own(me, id);
        repo.delete(t); // alerts keep their own copy of the values (alert.threshold_* columns)
        audit.record(me.userId(), "THRESHOLD_DELETED", describe(t));
    }

    /** FR-011: the suggested starting values, created only for a barangay that has no thresholds yet. */
    @Transactional
    public List<ThresholdResponse> createSuggested(AuthUser me) {
        if (repo.countByBarangayId(me.barangayId()) > 0) {
            throw new ApiException(HttpStatus.CONFLICT, "Suggested thresholds can only be added when you have none yet.");
        }
        record S(String name, String mm, Severity sev) {}
        List<RainfallThreshold> made = List.of(
                        new S("Advisory level", "30.0", Severity.ADVISORY),
                        new S("Warning level", "60.0", Severity.WARNING),
                        new S("Critical level", "100.0", Severity.CRITICAL)).stream()
                .map(s -> {
                    RainfallThreshold t = new RainfallThreshold(me.barangayId(), me.userId());
                    t.setName(s.name());
                    t.setRainfallMm(new BigDecimal(s.mm()));
                    t.setWindowHours(6);
                    t.setSeverity(s.sev());
                    return t;
                }).toList();
        List<ThresholdResponse> out = repo.saveAll(made).stream().map(ThresholdResponse::of).toList();
        audit.record(me.userId(), "THRESHOLDS_SUGGESTED_ADDED", "30/60/100 mm over 6 h");
        return out;
    }

    private RainfallThreshold own(AuthUser me, Long id) {
        return repo.findByThresholdIdAndBarangayId(id, me.barangayId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Threshold not found."));
    }

    private void apply(RainfallThreshold t, ThresholdRequest req, String name) {
        t.setName(name);
        t.setRainfallMm(req.rainfallMm());
        t.setWindowHours(req.windowHours());
        t.setSeverity(Severity.valueOf(req.severity()));
        t.setActive(req.active() == null || req.active());
        t.touch();
    }

    private ApiException duplicateName() {
        return new ApiException(HttpStatus.CONFLICT, "Please correct the highlighted fields.",
                Map.of("name", "You already have a threshold with this name."));
    }

    private String describe(RainfallThreshold t) {
        return t.getName() + ": " + t.getRainfallMm() + " mm / " + t.getWindowHours() + " h, " + t.getSeverity();
    }
}
