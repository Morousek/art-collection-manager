package cz.artcollectionmanager.feature.auth.service;

import cz.artcollectionmanager.common.exception.ResourceNotFoundException;
import cz.artcollectionmanager.feature.account.model.Invitation;
import java.util.UUID;
import cz.artcollectionmanager.feature.account.model.OrganizationMember;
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
import cz.artcollectionmanager.common.email.EmailService;
import cz.artcollectionmanager.feature.auth.provider.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserService userService;
    private final OrganizationService organizationService;
    private final InvitationService invitationService;
    private final RefreshTokenService refreshTokenService;
    private final VerificationTokenService verificationTokenService;
    private final EmailService emailService;
    private final JwtTokenProvider jwtTokenProvider;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.verification.base-url}")
    private String baseUrl;

    @Transactional
    public void register(RegisterRequest request) {
        if (userService.existsByEmail(request.email())) {
            throw new EmailAlreadyExistsException();
        }

        User user = userService.create(
                request.email(),
                request.password(),
                request.firstName(),
                request.lastName()
        );

        organizationService.createWithAdmin(
                request.organizationName(),
                request.organizationType(),
                user
        );

        String rawToken = verificationTokenService.issue(user, VerificationTokenType.EMAIL_VERIFICATION);
        emailService.sendEmailVerification(
                user.getEmail(),
                user.getFirstName(),
                baseUrl + "/verify?token=" + rawToken
        );
    }

    @Transactional
    public TokenPair login(LoginRequest request) {
        User user = userService.findByEmail(request.email())
                .orElseThrow(InvalidCredentialsException::new);

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }

        if (!user.isEmailVerified()) {
            throw new EmailNotVerifiedException();
        }

        OrganizationMember member = organizationService.findMemberByUserId(user.getId())
                .orElseThrow(InvalidCredentialsException::new);

        return issueTokenPair(user, member);
    }

    @Transactional
    public TokenPair verifyEmail(String rawToken) {
        VerificationToken token = verificationTokenService.validate(rawToken, VerificationTokenType.EMAIL_VERIFICATION);
        User user = token.getUser();

        userService.verifyEmail(user);
        verificationTokenService.consume(token);

        OrganizationMember member = organizationService.findMemberByUserId(user.getId())
                .orElseThrow(InvalidCredentialsException::new);

        return issueTokenPair(user, member);
    }

    @Transactional
    public void forgotPassword(String email) {
        userService.findByEmail(email).ifPresent(user -> {
            String rawToken = verificationTokenService.issue(user, VerificationTokenType.PASSWORD_RESET);
            emailService.sendPasswordReset(
                    user.getEmail(),
                    user.getFirstName(),
                    baseUrl + "/reset-password?token=" + rawToken
            );
        });
    }

    @Transactional
    public TokenPair resetPassword(String rawToken, String newPassword) {
        VerificationToken token = verificationTokenService.validate(rawToken, VerificationTokenType.PASSWORD_RESET);
        User user = token.getUser();

        userService.updatePassword(user, newPassword);
        verificationTokenService.consume(token);
        refreshTokenService.revokeAllByUser(user.getId());

        OrganizationMember member = organizationService.findMemberByUserId(user.getId())
                .orElseThrow(InvalidCredentialsException::new);

        return issueTokenPair(user, member);
    }

    @Transactional
    public void resendVerification(String email) {
        userService.findByEmail(email)
                .filter(user -> !user.isEmailVerified())
                .ifPresent(user -> {
                    String rawToken = verificationTokenService.issue(user, VerificationTokenType.EMAIL_VERIFICATION);
                    emailService.sendEmailVerificationResend(
                            user.getEmail(),
                            user.getFirstName(),
                            baseUrl + "/verify?token=" + rawToken
                    );
                });
    }

    @Transactional
    public TokenPair refresh(String rawRefreshToken) {
        User user = refreshTokenService.validateAndRotate(rawRefreshToken);

        OrganizationMember member = organizationService.findMemberByUserId(user.getId())
                .orElseThrow(InvalidCredentialsException::new);

        return issueTokenPair(user, member);
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        refreshTokenService.revoke(rawRefreshToken);
    }

    @Transactional
    public void changePassword(UUID userId, ChangePasswordRequest request) {
        User user = userService.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND"));
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }
        userService.updatePassword(user, request.newPassword());
        refreshTokenService.revokeAllByUser(userId);
    }

    @Transactional
    public TokenPair acceptInvite(AcceptInviteRequest request) {
        Invitation invitation = invitationService.validate(request.token());

        if (userService.existsByEmail(invitation.getEmail())) {
            throw new EmailAlreadyExistsException();
        }

        User user = userService.create(
                invitation.getEmail(),
                request.password(),
                request.firstName(),
                request.lastName()
        );
        userService.verifyEmail(user);

        organizationService.addMember(user, invitation.getOrganization(), invitation.getRole());
        invitationService.consume(invitation);

        OrganizationMember member = organizationService.findMemberByUserId(user.getId())
                .orElseThrow(InvalidCredentialsException::new);
        return issueTokenPair(user, member);
    }

    // ── Private ───────────────────────────────────────────────────────────────

    private TokenPair issueTokenPair(User user, OrganizationMember member) {
        String accessToken = jwtTokenProvider.generate(user, member);
        String refreshToken = refreshTokenService.issue(user);
        return new TokenPair(accessToken, refreshToken);
    }
}
