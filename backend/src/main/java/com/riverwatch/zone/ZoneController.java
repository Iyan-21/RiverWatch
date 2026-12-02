package com.riverwatch.zone;

import com.riverwatch.auth.AuthUser;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
public class ZoneController {
    private final ZoneService service;

    public ZoneController(ZoneService service) { this.service = service; }

    /** Residents pick their zone from their own barangay's list. */
    @GetMapping("/api/v1/resident/zones")
    public List<ZoneResponse> residentZones(@AuthenticationPrincipal AuthUser me) { return service.list(me.barangayId()); }

    @GetMapping("/api/v1/officer/zones")
    public List<ZoneResponse> list(@AuthenticationPrincipal AuthUser me) { return service.list(me.barangayId()); }

    @PostMapping("/api/v1/officer/zones")
    @ResponseStatus(HttpStatus.CREATED)
    public ZoneResponse create(@AuthenticationPrincipal AuthUser me, @Valid @RequestBody ZoneRequest req) {
        return service.create(me, req);
    }

    @PutMapping("/api/v1/officer/zones/{id}")
    public ZoneResponse update(@AuthenticationPrincipal AuthUser me, @PathVariable Long id,
                               @Valid @RequestBody ZoneRequest req) {
        return service.update(me, id, req);
    }

    @DeleteMapping("/api/v1/officer/zones/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AuthUser me, @PathVariable Long id) { service.delete(me, id); }
}
