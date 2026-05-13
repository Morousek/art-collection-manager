package cz.artcollectionmanager.feature.auth.service;

import cz.artcollectionmanager.common.email.EmailService;
import cz.artcollectionmanager.common.exception.ResourceNotFoundException;
import cz.artcollectionmanager.feature.account.model.Invitation;
import cz.artcollectionmanager.feature.account.model.Organization;
import cz.artcollectionmanager.feature.account.model.OrganizationMember;
import cz.artcollectionmanager.feature.account.model.OrganizationMemberId;
import cz.artcollectionmanager.feature.account.model.OrganizationType;
import cz.artcollectionmanager.feature.account.model.Role;
import cz.artcollectionmanager.feature.account.model.User;
import cz.artcollectionmanager.feature.account.service.InvitationService;
import cz.artcollectionmanager.feature.account.service.OrganizationService;
import cz.artcollectionmanager.feature.account.service.UserService;
import cz.artcollectionmanager.feature.auth.dto.AcceptInviteRequest;
import cz.artcollectionmanager.feature.auth.dto.ChangePasswordRequest;
import cz.artcollectionmanager.feature.auth.dto.LoginRequest;
import cz.artcollectionmanager.feature.auth.dto.RegisterRequest;
import cz.artcollectionmanager.feature.auth.dto.TokenPair;
import cz.artcollectionmanager.feature.auth.exception.EmailAlreadyExistsException;
import cz.artcollectionmanager.feature.auth.exception.EmailNotVerifiedException;
import cz.artcollectionmanager.feature.auth.exception.InvalidCredentialsException;
import cz.artcollectionmanager.feature.auth.model.VerificationToken;
import cz.artcollectionmanager.feature.auth.model.VerificationTokenType;
import cz.artcollectionmanager.feature.auth.provider.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock UserService userService;
    @Mock OrganizationService organizationService;
    @Mock InvitationService invitationService;
    @Mock RefreshTokenService refreshTokenService;
    @Mock VerificationTokenService verificationTokenService;
    @Mock EmailService emailService;
    @Mock JwtTokenProvider jwtTokenProvider;
    @Mock PasswordEncoder passwordEncoder;
    @InjectMocks AuthService service;

    static final String BASE_URL = "https://app.example.com";
    static final UUID USER_ID = UUID.randomUUID();
    static final UUID ORG_ID = UUID.randomUUID();

    @BeforeEach
    void injectBaseUrl() {
        ReflectionTestUtils.setField(service, "baseUrl", BASE_URL);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private static User user(boolean verified) {
        return User.builder()
                .id(USER_ID)
                .email("user@example.com")
                .passwordHash("$2a$hash")
                .firstName("Jan")
                .lastName("Novák")
                .emailVerified(verified)
                .build();
    }

    private static Organization organization() {
        return Organization.builder()
                .id(ORG_ID)
                .name("Galerie X")
                .type(OrganizationType.ORGANIZATION)
                .build();
    }

    private static OrganizationMember member(User user, Organization org, Role role) {
        return OrganizationMember.builder()
                .id(new OrganizationMemberId(user.getId(), org.getId()))
                .user(user)
                .organization(org)
                .role(role)
                .build();
    }

    private static VerificationToken verificationToken(User user, VerificationTokenType type) {
        return VerificationToken.builder()
                .id(UUID.randomUUID())
                .user(user)
                .type(type)
                .tokenHash("hash")
                .expiresAt(Instant.now().plusSeconds(3600))
                .used(false)
                .build();
    }

    // ── register ──────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("register")
    class Register {

        @Test
        void throwsEmailAlreadyExists_whenEmailTaken() {
            when(userService.existsByEmail("user@example.com")).thenReturn(true);

            assertThatThrownBy(() -> service.register(new RegisterRequest(
                    "user@example.com", "password123", "Jan", "Novák",
                    "Galerie X", OrganizationType.ORGANIZATION)))
                    .isInstanceOf(EmailAlreadyExistsException.class);

            verify(userService, never()).create(any(), any(), any(), any());
            verify(organizationService, never()).createWithAdmin(any(), any(), any());
        }

        @Test
        void createsUserOrganizationToken_andSendsVerificationEmail() {
            User created = user(false);
            when(userService.existsByEmail("user@example.com")).thenReturn(false);
            when(userService.create("user@example.com", "password123", "Jan", "Novák")).thenReturn(created);
            when(verificationTokenService.issue(created, VerificationTokenType.EMAIL_VERIFICATION))
                    .thenReturn("raw-token");

            service.register(new RegisterRequest(
                    "user@example.com", "password123", "Jan", "Novák",
                    "Galerie X", OrganizationType.ORGANIZATION));

            verify(organizationService).createWithAdmin("Galerie X", OrganizationType.ORGANIZATION, created);
            verify(emailService).sendEmailVerification(
                    "user@example.com", "Jan", BASE_URL + "/verify?token=raw-token");
        }
    }

    // ── login ─────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("login")
    class Login {

        @Test
        void throwsInvalidCredentials_whenEmailNotFound() {
            when(userService.findByEmail("user@example.com")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.login(new LoginRequest("user@example.com", "password")))
                    .isInstanceOf(InvalidCredentialsException.class);
        }

        @Test
        void throwsInvalidCredentials_whenPasswordWrong() {
            User u = user(true);
            when(userService.findByEmail("user@example.com")).thenReturn(Optional.of(u));
            when(passwordEncoder.matches("wrong", u.getPasswordHash())).thenReturn(false);

            assertThatThrownBy(() -> service.login(new LoginRequest("user@example.com", "wrong")))
                    .isInstanceOf(InvalidCredentialsException.class);
        }

        @Test
        void throwsEmailNotVerified_whenEmailUnverified() {
            User u = user(false);
            when(userService.findByEmail("user@example.com")).thenReturn(Optional.of(u));
            when(passwordEncoder.matches("password", u.getPasswordHash())).thenReturn(true);

            assertThatThrownBy(() -> service.login(new LoginRequest("user@example.com", "password")))
                    .isInstanceOf(EmailNotVerifiedException.class);
        }

        @Test
        void throwsInvalidCredentials_whenUserHasNoOrganizationMember() {
            // Corrupted state — verified user with no org membership cannot log in
            User u = user(true);
            when(userService.findByEmail("user@example.com")).thenReturn(Optional.of(u));
            when(passwordEncoder.matches("password", u.getPasswordHash())).thenReturn(true);
            when(organizationService.findMemberByUserId(USER_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.login(new LoginRequest("user@example.com", "password")))
                    .isInstanceOf(InvalidCredentialsException.class);
        }

        @Test
        void returnsTokenPair_onSuccess() {
            User u = user(true);
            Organization org = organization();
            OrganizationMember m = member(u, org, Role.ADMIN);
            when(userService.findByEmail("user@example.com")).thenReturn(Optional.of(u));
            when(passwordEncoder.matches("password", u.getPasswordHash())).thenReturn(true);
            when(organizationService.findMemberByUserId(USER_ID)).thenReturn(Optional.of(m));
            when(jwtTokenProvider.generate(u, m)).thenReturn("access-jwt");
            when(refreshTokenService.issue(u)).thenReturn("refresh-token");

            TokenPair pair = service.login(new LoginRequest("user@example.com", "password"));

            assertThat(pair.accessToken()).isEqualTo("access-jwt");
            assertThat(pair.refreshToken()).isEqualTo("refresh-token");
        }
    }

    // ── verifyEmail ───────────────────────────────────────────────────────────

    @Nested
    @DisplayName("verifyEmail")
    class VerifyEmail {

        @Test
        void marksEmailVerified_consumesToken_andReturnsTokenPair() {
            User u = user(false);
            VerificationToken token = verificationToken(u, VerificationTokenType.EMAIL_VERIFICATION);
            Organization org = organization();
            OrganizationMember m = member(u, org, Role.ADMIN);
            when(verificationTokenService.validate("raw-token", VerificationTokenType.EMAIL_VERIFICATION))
                    .thenReturn(token);
            when(organizationService.findMemberByUserId(USER_ID)).thenReturn(Optional.of(m));
            when(jwtTokenProvider.generate(u, m)).thenReturn("access");
            when(refreshTokenService.issue(u)).thenReturn("refresh");

            TokenPair pair = service.verifyEmail("raw-token");

            verify(userService).verifyEmail(u);
            verify(verificationTokenService).consume(token);
            assertThat(pair.accessToken()).isEqualTo("access");
        }

        @Test
        void throwsInvalidCredentials_whenUserHasNoMember() {
            User u = user(false);
            VerificationToken token = verificationToken(u, VerificationTokenType.EMAIL_VERIFICATION);
            when(verificationTokenService.validate("raw-token", VerificationTokenType.EMAIL_VERIFICATION))
                    .thenReturn(token);
            when(organizationService.findMemberByUserId(USER_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.verifyEmail("raw-token"))
                    .isInstanceOf(InvalidCredentialsException.class);
        }
    }

    // ── forgotPassword ────────────────────────────────────────────────────────

    @Nested
    @DisplayName("forgotPassword")
    class ForgotPassword {

        @Test
        void silentNoOp_whenEmailNotFound() {
            // Security: must not leak whether email exists in the system
            when(userService.findByEmail("unknown@example.com")).thenReturn(Optional.empty());

            service.forgotPassword("unknown@example.com");

            verify(verificationTokenService, never()).issue(any(), any());
            verify(emailService, never()).sendPasswordReset(any(), any(), any());
        }

        @Test
        void issuesTokenAndSendsEmail_whenUserExists() {
            User u = user(true);
            when(userService.findByEmail("user@example.com")).thenReturn(Optional.of(u));
            when(verificationTokenService.issue(u, VerificationTokenType.PASSWORD_RESET))
                    .thenReturn("reset-token");

            service.forgotPassword("user@example.com");

            verify(emailService).sendPasswordReset(
                    "user@example.com", "Jan", BASE_URL + "/reset-password?token=reset-token");
        }
    }

    // ── resetPassword ─────────────────────────────────────────────────────────

    @Nested
    @DisplayName("resetPassword")
    class ResetPassword {

        @Test
        void updatesPassword_revokesAllRefreshTokens_andReturnsTokenPair() {
            User u = user(true);
            VerificationToken token = verificationToken(u, VerificationTokenType.PASSWORD_RESET);
            Organization org = organization();
            OrganizationMember m = member(u, org, Role.ADMIN);
            when(verificationTokenService.validate("reset", VerificationTokenType.PASSWORD_RESET))
                    .thenReturn(token);
            when(organizationService.findMemberByUserId(USER_ID)).thenReturn(Optional.of(m));
            when(jwtTokenProvider.generate(u, m)).thenReturn("access");
            when(refreshTokenService.issue(u)).thenReturn("refresh");

            TokenPair pair = service.resetPassword("reset", "newPassword123");

            verify(userService).updatePassword(u, "newPassword123");
            verify(verificationTokenService).consume(token);
            verify(refreshTokenService).revokeAllByUser(USER_ID);
            assertThat(pair.accessToken()).isEqualTo("access");
        }
    }

    // ── resendVerification ────────────────────────────────────────────────────

    @Nested
    @DisplayName("resendVerification")
    class ResendVerification {

        @Test
        void silentNoOp_whenEmailNotFound() {
            when(userService.findByEmail("unknown@example.com")).thenReturn(Optional.empty());

            service.resendVerification("unknown@example.com");

            verify(verificationTokenService, never()).issue(any(), any());
            verify(emailService, never()).sendEmailVerificationResend(any(), any(), any());
        }

        @Test
        void silentNoOp_whenUserAlreadyVerified() {
            User u = user(true);
            when(userService.findByEmail("user@example.com")).thenReturn(Optional.of(u));

            service.resendVerification("user@example.com");

            verify(verificationTokenService, never()).issue(any(), any());
            verify(emailService, never()).sendEmailVerificationResend(any(), any(), any());
        }

        @Test
        void issuesTokenAndSendsEmail_whenUserUnverified() {
            User u = user(false);
            when(userService.findByEmail("user@example.com")).thenReturn(Optional.of(u));
            when(verificationTokenService.issue(u, VerificationTokenType.EMAIL_VERIFICATION))
                    .thenReturn("verify-token");

            service.resendVerification("user@example.com");

            verify(emailService).sendEmailVerificationResend(
                    "user@example.com", "Jan", BASE_URL + "/verify?token=verify-token");
        }
    }

    // ── refresh ───────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("refresh")
    class Refresh {

        @Test
        void returnsNewTokenPair_afterRotation() {
            User u = user(true);
            Organization org = organization();
            OrganizationMember m = member(u, org, Role.ADMIN);
            when(refreshTokenService.validateAndRotate("old-refresh")).thenReturn(u);
            when(organizationService.findMemberByUserId(USER_ID)).thenReturn(Optional.of(m));
            when(jwtTokenProvider.generate(u, m)).thenReturn("new-access");
            when(refreshTokenService.issue(u)).thenReturn("new-refresh");

            TokenPair pair = service.refresh("old-refresh");

            assertThat(pair.accessToken()).isEqualTo("new-access");
            assertThat(pair.refreshToken()).isEqualTo("new-refresh");
        }

        @Test
        void throwsInvalidCredentials_whenMemberMissing() {
            User u = user(true);
            when(refreshTokenService.validateAndRotate("old-refresh")).thenReturn(u);
            when(organizationService.findMemberByUserId(USER_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.refresh("old-refresh"))
                    .isInstanceOf(InvalidCredentialsException.class);
        }
    }

    // ── logout ────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("logout")
    class Logout {

        @Test
        void delegatesToRefreshTokenService() {
            service.logout("refresh-token-value");
            verify(refreshTokenService).revoke("refresh-token-value");
        }
    }

    // ── changePassword ────────────────────────────────────────────────────────

    @Nested
    @DisplayName("changePassword")
    class ChangePassword {

        @Test
        void throwsResourceNotFound_whenUserDoesNotExist() {
            when(userService.findById(USER_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.changePassword(USER_ID,
                    new ChangePasswordRequest("current", "newPassword123")))
                    .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        void throwsInvalidCredentials_whenCurrentPasswordWrong() {
            User u = user(true);
            when(userService.findById(USER_ID)).thenReturn(Optional.of(u));
            when(passwordEncoder.matches("wrong", u.getPasswordHash())).thenReturn(false);

            assertThatThrownBy(() -> service.changePassword(USER_ID,
                    new ChangePasswordRequest("wrong", "newPassword123")))
                    .isInstanceOf(InvalidCredentialsException.class);
            verify(userService, never()).updatePassword(any(), any());
            verify(refreshTokenService, never()).revokeAllByUser(any());
        }

        @Test
        void updatesPassword_andRevokesAllRefreshTokens() {
            User u = user(true);
            when(userService.findById(USER_ID)).thenReturn(Optional.of(u));
            when(passwordEncoder.matches("current", u.getPasswordHash())).thenReturn(true);

            service.changePassword(USER_ID, new ChangePasswordRequest("current", "newPassword123"));

            verify(userService).updatePassword(u, "newPassword123");
            verify(refreshTokenService).revokeAllByUser(USER_ID);
        }
    }

    // ── acceptInvite ──────────────────────────────────────────────────────────

    @Nested
    @DisplayName("acceptInvite")
    class AcceptInvite {

        private Invitation invitation(String email, Role role) {
            return Invitation.builder()
                    .id(UUID.randomUUID())
                    .email(email)
                    .organization(organization())
                    .role(role)
                    .tokenHash("hash")
                    .expiresAt(Instant.now().plusSeconds(3600))
                    .used(false)
                    .build();
        }

        @Test
        void throwsEmailAlreadyExists_whenUserAlreadyRegistered() {
            Invitation inv = invitation("invited@example.com", Role.EMPLOYEE);
            when(invitationService.validate("invite-token")).thenReturn(inv);
            when(userService.existsByEmail("invited@example.com")).thenReturn(true);

            assertThatThrownBy(() -> service.acceptInvite(new AcceptInviteRequest(
                    "invite-token", "Petr", "Pokorný", "password123")))
                    .isInstanceOf(EmailAlreadyExistsException.class);

            verify(userService, never()).create(any(), any(), any(), any());
            verify(invitationService, never()).consume(any());
        }

        @Test
        void createsVerifiedUser_addsMember_consumesInvitation_andReturnsTokenPair() {
            Invitation inv = invitation("invited@example.com", Role.EMPLOYEE);
            User created = User.builder()
                    .id(USER_ID).email("invited@example.com").firstName("Petr").lastName("Pokorný")
                    .passwordHash("hash").emailVerified(false).build();
            OrganizationMember m = member(created, inv.getOrganization(), Role.EMPLOYEE);
            when(invitationService.validate("invite-token")).thenReturn(inv);
            when(userService.existsByEmail("invited@example.com")).thenReturn(false);
            when(userService.create("invited@example.com", "password123", "Petr", "Pokorný"))
                    .thenReturn(created);
            when(organizationService.findMemberByUserId(USER_ID)).thenReturn(Optional.of(m));
            when(jwtTokenProvider.generate(created, m)).thenReturn("access");
            when(refreshTokenService.issue(created)).thenReturn("refresh");

            TokenPair pair = service.acceptInvite(new AcceptInviteRequest(
                    "invite-token", "Petr", "Pokorný", "password123"));

            verify(userService).verifyEmail(created);
            verify(organizationService).addMember(created, inv.getOrganization(), Role.EMPLOYEE);
            verify(invitationService).consume(inv);
            assertThat(pair.accessToken()).isEqualTo("access");
            assertThat(pair.refreshToken()).isEqualTo("refresh");
        }

        @Test
        void usesInvitedEmail_notRequestEmail() {
            // Email comes from the invitation, not from the request — prevents email substitution
            Invitation inv = invitation("invited@example.com", Role.ADMIN);
            User created = User.builder()
                    .id(USER_ID).email("invited@example.com").firstName("X").lastName("Y")
                    .passwordHash("h").build();
            OrganizationMember m = member(created, inv.getOrganization(), Role.ADMIN);
            when(invitationService.validate(anyString())).thenReturn(inv);
            when(userService.existsByEmail("invited@example.com")).thenReturn(false);
            when(userService.create(eq("invited@example.com"), anyString(), anyString(), anyString()))
                    .thenReturn(created);
            when(organizationService.findMemberByUserId(USER_ID)).thenReturn(Optional.of(m));
            when(jwtTokenProvider.generate(created, m)).thenReturn("a");
            when(refreshTokenService.issue(created)).thenReturn("r");

            service.acceptInvite(new AcceptInviteRequest("token", "X", "Y", "password123"));

            verify(userService).create(eq("invited@example.com"), eq("password123"), eq("X"), eq("Y"));
        }
    }
}
