package com.riverwatch.household;

import com.riverwatch.auth.AuthUser;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
public class HouseholdController {
    private final HouseholdService service;

    public HouseholdController(HouseholdService service) { this.service = service; }

    @GetMapping("/api/v1/resident/household")
    public HouseholdResponse get(@AuthenticationPrincipal AuthUser me) { return service.get(me); }

    @PutMapping("/api/v1/resident/household")
    public HouseholdResponse save(@AuthenticationPrincipal AuthUser me, @Valid @RequestBody HouseholdRequest req) {
        return service.save(me, req);
    }

    @PostMapping("/api/v1/resident/household/telegram-link")
    public HouseholdService.LinkInfo link(@AuthenticationPrincipal AuthUser me) { return service.createLinkCode(me); }

    @DeleteMapping("/api/v1/resident/household/telegram-link")
    public HouseholdResponse unlink(@AuthenticationPrincipal AuthUser me) { return service.unlink(me); }

    public record VerifyRequest(@jakarta.validation.constraints.NotBlank String status) {}

    @PutMapping("/api/v1/officer/households/{id}/verification")
    public OfficerHouseholdRow verify(@AuthenticationPrincipal AuthUser me, @PathVariable Long id,
                                      @Valid @RequestBody VerifyRequest req) {
        return service.verify(me, id, req.status());
    }

    @GetMapping("/api/v1/officer/households")
    public OfficerHouseholdPage officerList(@AuthenticationPrincipal AuthUser me,
                                            @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "25") int size) {
        return service.officerList(me, page, size);
    }
}
