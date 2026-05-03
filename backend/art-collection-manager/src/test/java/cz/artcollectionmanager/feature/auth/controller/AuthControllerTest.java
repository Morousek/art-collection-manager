package cz.artcollectionmanager.feature.auth.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import cz.artcollectionmanager.common.exception.GlobalExceptionHandler;
import cz.artcollectionmanager.feature.account.model.Organization;
import cz.artcollectionmanager.feature.account.model.OrganizationMember;
import cz.artcollectionmanager.feature.account.model.OrganizationType;
import cz.artcollectionmanager.feature.account.model.Role;
import cz.artcollectionmanager.feature.account.model.User;
import cz.artcollectionmanager.feature.account.service.OrganizationService;
import cz.artcollectionmanager.feature.account.service.UserService;
import cz.artcollectionmanager.feature.auth.dto.AcceptInviteRequest;
import cz.artcollectionmanager.feature.auth.dto.ChangePasswordRequest;
import cz.artcollectionmanager.feature.auth.dto.ForgotPasswordRequest;
import cz.artcollectionmanager.feature.auth.dto.LoginRequest;
import cz.artcollectionmanager.feature.auth.dto.RegisterRequest;
import cz.artcollectionmanager.feature.auth.dto.ResendVerificationRequest;
import cz.artcollectionmanager.feature.auth.dto.ResetPasswordRequest;
import cz.artcollectionmanager.feature.auth.dto.TokenPair;
import cz.artcollectionmanager.feature.auth.dto.VerifyEmailRequest;
import cz.artcollectionmanager.feature.auth.exception.EmailAlreadyExistsException;
import cz.artcollectionmanager.feature.auth.exception.EmailNotVerifiedException;
import cz.artcollectionmanager.feature.auth.exception.InvalidCredentialsException;
import cz.artcollectionmanager.feature.auth.exception.InvalidRefreshTokenException;
import cz.artcollectionmanager.feature.auth.exception.VerificationTokenExpiredException;
import cz.artcollectionmanager.feature.auth.provider.CookieProvider;
import cz.artcollectionmanager.feature.auth.service.AuthService;
import cz.artcollectionmanager.common.exception.ResourceNotFoundException;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock AuthService authService;
    @Spy CookieProvider cookieProvider = new CookieProvider(15 * 60_000L, 30L, false);
    @Mock UserService userService;
    @Mock OrganizationService organizationService;
    @InjectMocks AuthController controller;

    MockMvc mockMvc;
    final ObjectMapper objectMapper = new ObjectMapper();

    static final UUID USER_ID = UUID.randomUUID();
    static final UUID ORG_ID = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mockMvc = MockMvcBuilders
                .standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    private static TokenPair tokens() {
        return new TokenPair("access-jwt", "refresh-token");
    }

    private static Authentication authenticatedUser() {
        return new UsernamePasswordAuthenticationToken(USER_ID, null);
    }

    // ── POST /auth/register ──────────────────────────────────────────────────

    @Nested
    @DisplayName("POST /auth/register")
    class Register {

        @Test
        void returns202_whenValid() throws Exception {
            RegisterRequest request = new RegisterRequest("u@example.com", "password123",
                    "Jan", "Novák", "Galerie", OrganizationType.ORGANIZATION);

            mockMvc.perform(post("/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isAccepted());

            verify(authService).register(any());
        }

        @Test
        void returns400_whenEmailMalformed() throws Exception {
            RegisterRequest request = new RegisterRequest("not-an-email", "password123",
                    "X", "Y", "Org", OrganizationType.ORGANIZATION);

            mockMvc.perform(post("/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        void returns400_whenPasswordTooShort() throws Exception {
            RegisterRequest request = new RegisterRequest("u@example.com", "short",
                    "X", "Y", "Org", OrganizationType.ORGANIZATION);

            mockMvc.perform(post("/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        void returns409_whenEmailAlreadyExists() throws Exception {
            doThrow(new EmailAlreadyExistsException()).when(authService).register(any());
            RegisterRequest request = new RegisterRequest("u@example.com", "password123",
                    "X", "Y", "Org", OrganizationType.ORGANIZATION);

            mockMvc.perform(post("/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("AUTH_EMAIL_EXISTS"));
        }
    }

    // ── POST /auth/login ─────────────────────────────────────────────────────

    @Nested
    @DisplayName("POST /auth/login")
    class Login {

        @Test
        void returns200_andSetsCookies() throws Exception {
            when(authService.login(any())).thenReturn(tokens());

            mockMvc.perform(post("/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(new LoginRequest("u@example.com", "password"))))
                    .andExpect(status().isOk())
                    .andExpect(cookie().exists(CookieProvider.ACCESS_TOKEN_COOKIE))
                    .andExpect(cookie().exists(CookieProvider.REFRESH_TOKEN_COOKIE))
                    .andExpect(cookie().value(CookieProvider.ACCESS_TOKEN_COOKIE, "access-jwt"))
                    .andExpect(cookie().httpOnly(CookieProvider.ACCESS_TOKEN_COOKIE, true));
        }

        @Test
        void returns401_whenBadCredentials() throws Exception {
            when(authService.login(any())).thenThrow(new InvalidCredentialsException());

            mockMvc.perform(post("/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(new LoginRequest("u@example.com", "wrong"))))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("AUTH_CREDENTIALS_INVALID"));
        }

        @Test
        void returns401_whenEmailNotVerified() throws Exception {
            when(authService.login(any())).thenThrow(new EmailNotVerifiedException());

            mockMvc.perform(post("/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(new LoginRequest("u@example.com", "password"))))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("AUTH_EMAIL_NOT_VERIFIED"));
        }

        @Test
        void returns400_whenEmailMalformed() throws Exception {
            mockMvc.perform(post("/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(new LoginRequest("not-email", "password"))))
                    .andExpect(status().isBadRequest());
        }
    }

    // ── POST /auth/verify ────────────────────────────────────────────────────

    @Nested
    @DisplayName("POST /auth/verify")
    class Verify {

        @Test
        void returns200_andSetsCookies() throws Exception {
            when(authService.verifyEmail("token")).thenReturn(tokens());

            mockMvc.perform(post("/auth/verify")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(new VerifyEmailRequest("token"))))
                    .andExpect(status().isOk())
                    .andExpect(cookie().exists(CookieProvider.ACCESS_TOKEN_COOKIE));
        }

        @Test
        void returns400_whenTokenExpired() throws Exception {
            when(authService.verifyEmail("token")).thenThrow(new VerificationTokenExpiredException());

            mockMvc.perform(post("/auth/verify")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(new VerifyEmailRequest("token"))))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("AUTH_TOKEN_EXPIRED"));
        }
    }

    // ── POST /auth/forgot-password ────────────────────────────────────────────

    @Nested
    @DisplayName("POST /auth/forgot-password")
    class ForgotPassword {

        @Test
        void returns200_evenForUnknownEmail() throws Exception {
            // Service silently no-ops for unknown emails — security: don't leak existence
            mockMvc.perform(post("/auth/forgot-password")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(new ForgotPasswordRequest("any@example.com"))))
                    .andExpect(status().isOk());

            verify(authService).forgotPassword("any@example.com");
        }
    }

    // ── POST /auth/reset-password ────────────────────────────────────────────

    @Nested
    @DisplayName("POST /auth/reset-password")
    class ResetPassword {

        @Test
        void returns200_andSetsCookies() throws Exception {
            when(authService.resetPassword("token", "newPassword123")).thenReturn(tokens());

            mockMvc.perform(post("/auth/reset-password")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(new ResetPasswordRequest("token", "newPassword123"))))
                    .andExpect(status().isOk())
                    .andExpect(cookie().exists(CookieProvider.ACCESS_TOKEN_COOKIE));
        }

        @Test
        void returns400_whenPasswordTooShort() throws Exception {
            mockMvc.perform(post("/auth/reset-password")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(new ResetPasswordRequest("token", "short"))))
                    .andExpect(status().isBadRequest());
        }
    }

    // ── POST /auth/resend-verification ────────────────────────────────────────

    @Nested
    @DisplayName("POST /auth/resend-verification")
    class ResendVerification {

        @Test
        void returns200_evenForUnknownEmail() throws Exception {
            mockMvc.perform(post("/auth/resend-verification")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(new ResendVerificationRequest("u@example.com"))))
                    .andExpect(status().isOk());
        }
    }

    // ── POST /auth/refresh ───────────────────────────────────────────────────

    @Nested
    @DisplayName("POST /auth/refresh")
    class Refresh {

        @Test
        void returns200_whenRefreshCookiePresent() throws Exception {
            when(authService.refresh("refresh-cookie-value")).thenReturn(tokens());

            mockMvc.perform(post("/auth/refresh")
                            .cookie(new Cookie(CookieProvider.REFRESH_TOKEN_COOKIE, "refresh-cookie-value")))
                    .andExpect(status().isOk())
                    .andExpect(cookie().exists(CookieProvider.ACCESS_TOKEN_COOKIE));
        }

        @Test
        void returns401_whenRefreshCookieMissing() throws Exception {
            mockMvc.perform(post("/auth/refresh"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("AUTH_TOKEN_INVALID"));
        }

        @Test
        void returns401_whenServiceRejectsToken() throws Exception {
            when(authService.refresh("refresh")).thenThrow(new InvalidRefreshTokenException());

            mockMvc.perform(post("/auth/refresh")
                            .cookie(new Cookie(CookieProvider.REFRESH_TOKEN_COOKIE, "refresh")))
                    .andExpect(status().isUnauthorized());
        }
    }

    // ── GET /auth/me ─────────────────────────────────────────────────────────

    @Nested
    @DisplayName("GET /auth/me")
    class Me {

        @Test
        void returns200_forAuthenticatedUser() throws Exception {
            User user = User.builder()
                    .id(USER_ID)
                    .email("u@example.com")
                    .firstName("Jan")
                    .lastName("Novák")
                    .build();
            Organization organization = Organization.builder()
                    .id(ORG_ID)
                    .name("Galerie")
                    .type(OrganizationType.ORGANIZATION)
                    .build();
            OrganizationMember member = OrganizationMember.builder()
                    .user(user)
                    .organization(organization)
                    .role(Role.ADMIN)
                    .build();
            when(userService.findById(USER_ID)).thenReturn(Optional.of(user));
            when(organizationService.findMemberByUserId(USER_ID)).thenReturn(Optional.of(member));

            mockMvc.perform(get("/auth/me").principal(authenticatedUser()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.email").value("u@example.com"))
                    .andExpect(jsonPath("$.role").value("ADMIN"))
                    .andExpect(jsonPath("$.organizationName").value("Galerie"));
        }

        @Test
        void returns404_whenAuthenticatedUserNoLongerExists() throws Exception {
            when(userService.findById(USER_ID)).thenReturn(Optional.empty());

            mockMvc.perform(get("/auth/me").principal(authenticatedUser()))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
        }
    }

    // ── POST /auth/accept-invite ──────────────────────────────────────────────

    @Nested
    @DisplayName("POST /auth/accept-invite")
    class AcceptInvite {

        @Test
        void returns200_andSetsCookies() throws Exception {
            when(authService.acceptInvite(any())).thenReturn(tokens());

            mockMvc.perform(post("/auth/accept-invite")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(
                                    new AcceptInviteRequest("invite-token", "Petr", "Pokorný", "password123"))))
                    .andExpect(status().isOk())
                    .andExpect(cookie().exists(CookieProvider.ACCESS_TOKEN_COOKIE));
        }

        @Test
        void returns409_whenEmailAlreadyExists() throws Exception {
            when(authService.acceptInvite(any())).thenThrow(new EmailAlreadyExistsException());

            mockMvc.perform(post("/auth/accept-invite")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(
                                    new AcceptInviteRequest("token", "X", "Y", "password123"))))
                    .andExpect(status().isConflict());
        }
    }

    @Nested
    @DisplayName("POST /auth/change-password")
    class ChangePassword {

        @Test
        void returns200_forAuthenticatedUser() throws Exception {
            mockMvc.perform(post("/auth/change-password")
                            .principal(authenticatedUser())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(
                                    new ChangePasswordRequest("currentPassword", "newPassword123"))))
                    .andExpect(status().isOk());

            verify(authService).changePassword(eq(USER_ID), any());
        }

        @Test
        void returns401_whenCurrentPasswordInvalid() throws Exception {
            doThrow(new InvalidCredentialsException()).when(authService).changePassword(eq(USER_ID), any());

            mockMvc.perform(post("/auth/change-password")
                            .principal(authenticatedUser())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(
                                    new ChangePasswordRequest("wrongPassword", "newPassword123"))))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("AUTH_CREDENTIALS_INVALID"));
        }

        @Test
        void returns400_whenNewPasswordTooShort() throws Exception {
            mockMvc.perform(post("/auth/change-password")
                            .principal(authenticatedUser())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(
                                    new ChangePasswordRequest("current", "short"))))
                    .andExpect(status().isBadRequest());
        }
    }

    // ── POST /auth/logout ────────────────────────────────────────────────────

    @Nested
    @DisplayName("POST /auth/logout")
    class Logout {

        @Test
        void clearsCookies_evenWithoutToken() throws Exception {
            mockMvc.perform(post("/auth/logout"))
                    .andExpect(status().isOk())
                    .andExpect(header().exists("Set-Cookie"));
        }

        @Test
        void revokesRefreshToken_whenCookiePresent() throws Exception {
            mockMvc.perform(post("/auth/logout")
                            .cookie(new Cookie(CookieProvider.REFRESH_TOKEN_COOKIE, "rev")))
                    .andExpect(status().isOk());

            verify(authService).logout("rev");
        }
    }
}
