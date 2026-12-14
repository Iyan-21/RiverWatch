package com.riverwatch.admin;

import com.riverwatch.auth.AuthUser;
import com.riverwatch.auth.UserResponse;
import com.riverwatch.common.ApiException;
import com.riverwatch.common.AuditService;
import com.riverwatch.user.*;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

/** FR-003: the System Administrator approves or rejects officer accounts. */
@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {
    public record PendingOfficersPage(List<UserResponse> items, int page, int size, long total) {}

    private final UserAccountRepository users;
    private final AuditService audit;

    public AdminController(UserAccountRepository users, AuditService audit) {
        this.users = users;
        this.audit = audit;
    }

    @GetMapping("/officers/pending")
    public PendingOfficersPage pendingOfficers(@RequestParam(defaultValue = "0") int page,
                                               @RequestParam(defaultValue = "25") int size) {
        int pageNumber = Math.max(0, page);
        int pageSize = Math.min(100, Math.max(1, size));
        Page<UserAccount> result = users.findByRoleAndAccountStatus(Role.OFFICER, AccountStatus.PENDING,
                PageRequest.of(pageNumber, pageSize, Sort.by("createdAt").ascending()));
        return new PendingOfficersPage(result.getContent().stream().map(UserResponse::of).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements());
    }

    @PostMapping("/officers/{id}/approve")
    @Transactional
    public UserResponse approve(@PathVariable Long id, @AuthenticationPrincipal AuthUser admin) {
        return decide(id, admin, AccountStatus.ACTIVE, "OFFICER_APPROVED");
    }

    @PostMapping("/officers/{id}/reject")
    @Transactional
    public UserResponse reject(@PathVariable Long id, @AuthenticationPrincipal AuthUser admin) {
        return decide(id, admin, AccountStatus.REJECTED, "OFFICER_REJECTED");
    }

    private UserResponse decide(Long id, AuthUser admin, AccountStatus newStatus, String action) {
        UserAccount officer = users.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Officer account not found."));
        if (officer.getRole() != Role.OFFICER || officer.getAccountStatus() != AccountStatus.PENDING) {
            throw new ApiException(HttpStatus.CONFLICT, "This account is not waiting for approval.");
        }
        officer.setAccountStatus(newStatus);
        users.save(officer);
        audit.record(admin.userId(), action, "officer=" + officer.getUserId());
        return UserResponse.of(officer);
    }
}
