package com.riverwatch.threshold;

import com.riverwatch.auth.AuthUser;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** Officer-only (URL rule in SecurityConfig). FR-008 to FR-011. */
@RestController
@RequestMapping("/api/v1/officer/thresholds")
public class ThresholdController {
    private final ThresholdService service;

    public ThresholdController(ThresholdService service) { this.service = service; }

    @GetMapping
    public List<ThresholdResponse> list(@AuthenticationPrincipal AuthUser me) { return service.list(me); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ThresholdResponse create(@AuthenticationPrincipal AuthUser me, @Valid @RequestBody ThresholdRequest req) {
        return service.create(me, req);
    }

    @PostMapping("/suggested")
    @ResponseStatus(HttpStatus.CREATED)
    public List<ThresholdResponse> suggested(@AuthenticationPrincipal AuthUser me) { return service.createSuggested(me); }

    @PutMapping("/{id}")
    public ThresholdResponse update(@AuthenticationPrincipal AuthUser me, @PathVariable Long id,
                                    @Valid @RequestBody ThresholdRequest req) {
        return service.update(me, id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AuthUser me, @PathVariable Long id) { service.delete(me, id); }
}
