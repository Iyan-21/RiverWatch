package com.riverwatch.account;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.riverwatch.auth.AuthUser;
import com.riverwatch.auth.JwtService;
import com.riverwatch.auth.UserResponse;
import com.riverwatch.auth.UserSessionRepository;
import com.riverwatch.common.GlobalExceptionHandler;
import com.riverwatch.config.AppProperties;
import com.riverwatch.config.SecurityConfig;
import com.riverwatch.user.Role;
import com.riverwatch.user.UserAccountRepository;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@WebMvcTest(AccountController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class AccountControllerTest {
    @Autowired MockMvc mvc;
    @MockBean AccountService accounts;
    @MockBean JwtService jwt;
    @MockBean UserSessionRepository sessions;
    @MockBean UserAccountRepository users;
    @MockBean AppProperties properties;

    private RequestPostProcessor asUser(long id) {
        AuthUser principal = new AuthUser(id, "user" + id + "@example.com", Role.RESIDENT, 1L, UUID.randomUUID());
        var auth = new UsernamePasswordAuthenticationToken(principal, null,
                java.util.List.of(new SimpleGrantedAuthority("ROLE_RESIDENT")));
        return authentication(auth);
    }

    @Test
    void unauthenticatedProfileRequestReturns401() throws Exception {
        mvc.perform(get("/api/v1/profile"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void invalidProfileRequestReturns400WithFieldErrors() throws Exception {
        mvc.perform(put("/api/v1/profile").with(asUser(7))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"\",\"email\":\"bad\",\"phoneNumber\":\"x\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.fullName").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists());
        verifyNoInteractions(accounts);
    }

    @Test
    void validProfileRequestUpdatesTheAuthenticatedAccount() throws Exception {
        when(accounts.updateProfile(eq(7L), any(ProfileRequest.class)))
                .thenReturn(new UserResponse(7L, "A Resident", "resident@example.com", "09171234567", "RESIDENT", "ACTIVE",
                        new UserResponse.BarangayInfo(1L, "Test", "Cebu")));
        mvc.perform(put("/api/v1/profile").with(asUser(7))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"A Resident\",\"email\":\"resident@example.com\",\"phoneNumber\":\"09171234567\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(7))
                .andExpect(jsonPath("$.email").value("resident@example.com"));
        verify(accounts).updateProfile(eq(7L), any(ProfileRequest.class));
    }

    @Test
    void profileReadsOnlyTheAuthenticatedUsersRecord() throws Exception {
        when(accounts.getProfile(7L))
                .thenReturn(new UserResponse(7L, "A Resident", "resident@example.com", "09171234567", "RESIDENT", "ACTIVE",
                        new UserResponse.BarangayInfo(1L, "Test", "Cebu")));
        mvc.perform(get("/api/v1/profile").with(asUser(7)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.userId").value(7))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
        verify(accounts).getProfile(7L);
    }

    @Test
    void addingAnotherUsersIdToTheProfileUrlDoesNotExposeThatRecord() throws Exception {
        mvc.perform(get("/api/v1/profile/8").with(asUser(7)))
                .andExpect(status().isNotFound());
        verifyNoInteractions(accounts);
    }

    @Test
    void requestWithoutJsonBodyReturnsConsistent400() throws Exception {
        mvc.perform(put("/api/v1/profile").with(asUser(7)).contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").exists());
    }

    @Test
    void changePasswordRequiresAuthentication() throws Exception {
        mvc.perform(post("/api/v1/auth/change-password").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"oldpassword\",\"newPassword\":\"newpassword\",\"confirmPassword\":\"newpassword\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unknownProfileRouteDoesNotReturnAccountData() throws Exception {
        mvc.perform(get("/api/v1/profile/999").with(asUser(7)))
                .andExpect(status().isNotFound());
        verifyNoInteractions(accounts);
    }

    @Test
    void residentCannotCallOfficerEndpointEvenWhenCallingTheApiDirectly() throws Exception {
        mvc.perform(get("/api/v1/officer/thresholds").with(asUser(7)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }
}
