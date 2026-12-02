package com.riverwatch.zone;

import com.riverwatch.auth.AuthUser;
import com.riverwatch.common.ApiException;
import com.riverwatch.common.AuditService;
import com.riverwatch.household.HouseholdRepository;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Flood zones for the officer's own barangay (supports FR-020 and the household registration in FR-016). */
@Service
public class ZoneService {
    private final FloodZoneRepository repo;
    private final HouseholdRepository households;
    private final AuditService audit;

    public ZoneService(FloodZoneRepository repo, HouseholdRepository households, AuditService audit) {
        this.repo = repo;
        this.households = households;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<ZoneResponse> list(Long barangayId) {
        return repo.findByBarangayIdOrderByNameAsc(barangayId).stream().map(ZoneResponse::of).toList();
    }

    @Transactional
    public ZoneResponse create(AuthUser me, ZoneRequest req) {
        String name = req.name().trim();
        if (repo.existsByBarangayIdAndNameIgnoreCase(me.barangayId(), name)) throw dup();
        FloodZone z = new FloodZone(me.barangayId());
        z.setName(name);
        z.setRiskLevel(req.riskLevel());
        z = repo.save(z);
        audit.record(me.userId(), "ZONE_CREATED", name + " (" + req.riskLevel() + ")");
        return ZoneResponse.of(z);
    }

    @Transactional
    public ZoneResponse update(AuthUser me, Long id, ZoneRequest req) {
        FloodZone z = own(me, id);
        String name = req.name().trim();
        if (repo.existsByBarangayIdAndNameIgnoreCaseAndZoneIdNot(me.barangayId(), name, id)) throw dup();
        z.setName(name);
        z.setRiskLevel(req.riskLevel());
        audit.record(me.userId(), "ZONE_UPDATED", name + " (" + req.riskLevel() + ")");
        return ZoneResponse.of(repo.save(z));
    }

    @Transactional
    public void delete(AuthUser me, Long id) {
        FloodZone z = own(me, id);
        long used = households.countByZoneId(id);
        if (used > 0) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "This zone is used by " + used + " household(s). Move them first before deleting it.");
        }
        repo.delete(z);
        audit.record(me.userId(), "ZONE_DELETED", z.getName());
    }

    private FloodZone own(AuthUser me, Long id) {
        return repo.findByZoneIdAndBarangayId(id, me.barangayId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Zone not found."));
    }

    private ApiException dup() {
        return new ApiException(HttpStatus.CONFLICT, "Please correct the highlighted fields.",
                Map.of("name", "A zone with this name already exists."));
    }
}
