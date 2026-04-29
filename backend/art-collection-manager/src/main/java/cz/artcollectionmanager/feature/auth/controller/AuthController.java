package cz.artcollectionmanager.feature.auth.controller;

import cz.artcollectionmanager.common.exception.ResourceNotFoundException;
import cz.artcollectionmanager.feature.account.model.OrganizationMember;
import cz.artcollectionmanager.feature.account.model.User;
import cz.artcollectionmanager.feature.account.service.OrganizationService;
import cz.artcollectionmanager.feature.account.service.UserService;
import cz.artcollectionmanager.feature.auth.dto.*;
import cz.artcollectionmanager.feature.auth.exception.InvalidRefreshTokenException;
import cz.artcollectionmanager.feature.auth.provider.CookieProvider;
import cz.artcollectionmanager.feature.auth.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final CookieProvider cookieProvider;
    private final UserService userService;
    private final OrganizationService organizationService;

    @PostMapping("/register")
    public ResponseEntity<Void> register(
            @Valid @RequestBody RegisterRequest request
    ) {
        authService.register(request);
        return ResponseEntity.status(HttpStatus.ACCEPTED).build();
    }

    @PostMapping("/login")
    public ResponseEntity<Void> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletResponse response
    ) {
        TokenPair tokens = authService.login(request);
        setTokenCookies(response, tokens);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/verify")
    public ResponseEntity<Void> verify(
            @Valid @RequestBody VerifyEmailRequest request,
            HttpServletResponse response
    ) {
        TokenPair tokens = authService.verifyEmail(request.token());
        setTokenCookies(response, tokens);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<Void> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request
    ) {
        authService.forgotPassword(request.email());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Void> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request,
            HttpServletResponse response
    ) {
        TokenPair tokens = authService.resetPassword(request.token(), request.password());
        setTokenCookies(response, tokens);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/resend-verification")
    public ResponseEntity<Void> resendVerification(
            @Valid @RequestBody ResendVerificationRequest request
    ) {
        authService.resendVerification(request.email());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/refresh")
    public ResponseEntity<Void> refresh(
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        String rawRefreshToken = cookieProvider.extractRefreshToken(request)
                .orElseThrow(InvalidRefreshTokenException::new);
        TokenPair tokens = authService.refresh(rawRefreshToken);
        setTokenCookies(response, tokens);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/me")
    public ResponseEntity<MeResponse> me(Authentication authentication) {
        UUID userId = (UUID) authentication.getPrincipal();
        User user = userService.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND"));
        OrganizationMember member = organizationService.findMemberByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("MEMBER_NOT_FOUND"));
        return ResponseEntity.ok(new MeResponse(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                member.getRole().name(),
                member.getOrganization().getName()
        ));
    }

    @PostMapping("/accept-invite")
    public ResponseEntity<Void> acceptInvite(
            @Valid @RequestBody AcceptInviteRequest request,
            HttpServletResponse response
    ) {
        TokenPair tokens = authService.acceptInvite(request);
        setTokenCookies(response, tokens);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/change-password")
    public ResponseEntity<Void> changePassword(
            @Valid @RequestBody ChangePasswordRequest request,
            Authentication authentication
    ) {
        UUID userId = (UUID) authentication.getPrincipal();
        authService.changePassword(userId, request);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        cookieProvider.extractRefreshToken(request)
                .ifPresent(authService::logout);
        response.addHeader(HttpHeaders.SET_COOKIE, cookieProvider.clearAccessTokenCookie().toString());
        response.addHeader(HttpHeaders.SET_COOKIE, cookieProvider.clearRefreshTokenCookie().toString());
        return ResponseEntity.ok().build();
    }

    // ── Private ───────────────────────────────────────────────────────────────

    private void setTokenCookies(HttpServletResponse response, TokenPair tokens) {
        response.addHeader(HttpHeaders.SET_COOKIE, cookieProvider.createAccessTokenCookie(tokens.accessToken()).toString());
        response.addHeader(HttpHeaders.SET_COOKIE, cookieProvider.createRefreshTokenCookie(tokens.refreshToken()).toString());
    }
}
