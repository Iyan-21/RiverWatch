package com.riverwatch.admin;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.riverwatch.auth.JwtService;
import com.riverwatch.auth.UserSessionRepository;
import com.riverwatch.common.AuditService;
import com.riverwatch.common.GlobalExceptionHandler;
import com.riverwatch.config.AppProperties;
import com.riverwatch.config.SecurityConfig;
import com.riverwatch.user.AccountStatus;
import com.riverwatch.user.Role;
import com.riverwatch.user.UserAccount;
import com.riverwatch.user.UserAccountRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AdminController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class AdminEndpointSecurityTest {
    @Autowired MockMvc mvc;

    @MockBean UserAccountRepository users;
    @MockBean AuditService audit;
    @MockBean JwtService jwt;
    @MockBean UserSessionRepository sessions;
    @MockBean AppProperties properties;

    @Test
    void pendingOfficerListRejectsUnauthenticatedRequests() throws Exception {
        mvc.perform(get("/api/v1/admin/officers/pending"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        verifyNoInteractions(users);
    }

    @Test
    void pendingOfficerListRejectsAuthenticatedNonAdmins() throws Exception {
        mvc.perform(get("/api/v1/admin/officers/pending").with(user("officer").roles("OFFICER")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        verifyNoInteractions(users);
    }

    @Test
    void pendingOfficerListIsAvailableToAdmins() throws Exception {
        when(users.findByRoleAndAccountStatus(eq(Role.OFFICER), eq(AccountStatus.PENDING), any(Pageable.class)))
                .thenReturn(new PageImpl<UserAccount>(List.of(), PageRequest.of(0, 25), 0));

        mvc.perform(get("/api/v1/admin/officers/pending").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(25))
                .andExpect(jsonPath("$.total").value(0));

        verify(users).findByRoleAndAccountStatus(eq(Role.OFFICER), eq(AccountStatus.PENDING), any(Pageable.class));
    }
}
