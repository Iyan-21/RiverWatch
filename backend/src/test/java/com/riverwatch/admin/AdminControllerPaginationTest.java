package com.riverwatch.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.riverwatch.common.AuditService;
import com.riverwatch.user.AccountStatus;
import com.riverwatch.user.Role;
import com.riverwatch.user.UserAccount;
import com.riverwatch.user.UserAccountRepository;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

class AdminControllerPaginationTest {
    private UserAccountRepository users;
    private AdminController controller;

    @BeforeEach
    void setUp() {
        users = mock(UserAccountRepository.class);
        controller = new AdminController(users, mock(AuditService.class));
    }

    @Test
    void clampsNegativePageAndOversizedPageSize() {
        Pageable expectedPage = PageRequest.of(0, 100, Sort.by("createdAt").ascending());
        when(users.findByRoleAndAccountStatus(eq(Role.OFFICER), eq(AccountStatus.PENDING),
                org.mockito.ArgumentMatchers.any(Pageable.class)))
                .thenReturn(new PageImpl<UserAccount>(List.of(), expectedPage, 0));

        AdminController.PendingOfficersPage result = controller.pendingOfficers(-2, 500);

        assertEquals(0, result.page());
        assertEquals(100, result.size());
        assertEquals(0, result.total());
        assertEquals(List.of(), result.items());
        verify(users).findByRoleAndAccountStatus(Role.OFFICER, AccountStatus.PENDING, expectedPage);
    }

    @Test
    void clampsPageSizeBelowOneToOne() {
        Pageable expectedPage = PageRequest.of(3, 1, Sort.by("createdAt").ascending());
        when(users.findByRoleAndAccountStatus(eq(Role.OFFICER), eq(AccountStatus.PENDING),
                org.mockito.ArgumentMatchers.any(Pageable.class)))
                .thenReturn(new PageImpl<UserAccount>(List.of(), expectedPage, 2));

        AdminController.PendingOfficersPage result = controller.pendingOfficers(3, 0);

        assertEquals(3, result.page());
        assertEquals(1, result.size());
        assertEquals(2, result.total());
        verify(users).findByRoleAndAccountStatus(Role.OFFICER, AccountStatus.PENDING, expectedPage);
    }
}
