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
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "Authentication", description = "User authentication and account access")
public class AuthController {

    private final AuthService authService;
    private final CookieProvider cookieProvider;
    private final UserService userService;
    private final OrganizationService organizationService;

    @Operation(summary = "Register a new user and organization.")
    @ApiResponses({
            @ApiResponse(responseCode = "202", description = "Registration accepted."),
            @ApiResponse(responseCode = "400", description = "Validation error."),
            @ApiResponse(responseCode = "409", description = "Email already in use.")
    })
    @PostMapping("/register")
    public ResponseEntity<Void> register(
            @Valid @RequestBody RegisterRequest request
    ) {
        authService.register(request);
        return ResponseEntity.status(HttpStatus.ACCEPTED).build();
    }

    @Operation(summary = "Log in a user.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "User logged in."),
            @ApiResponse(responseCode = "401", description = "Invalid credentials.")
    })
    @PostMapping("/login")
    public ResponseEntity<Void> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletResponse response
    ) {
        TokenPair tokens = authService.login(request);
        setTokenCookies(response, tokens);
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Verify a user's email address.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Email verified."),
            @ApiResponse(responseCode = "400", description = "Invalid or expired verification token.")
    })
    @PostMapping("/verify")
    public ResponseEntity<Void> verify(
            @Valid @RequestBody VerifyEmailRequest request,
            HttpServletResponse response
    ) {
        TokenPair tokens = authService.verifyEmail(request.token());
        setTokenCookies(response, tokens);
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Request a password reset email.")
    @ApiResponse(responseCode = "200", description = "Password reset request processed.")
    @PostMapping("/forgot-password")
    public ResponseEntity<Void> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request
    ) {
        authService.forgotPassword(request.email());
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Reset a password using a reset token.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Password reset."),
            @ApiResponse(responseCode = "400", description = "Invalid or expired reset token.")
    })
    @PostMapping("/reset-password")
    public ResponseEntity<Void> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request,
            HttpServletResponse response
    ) {
        TokenPair tokens = authService.resetPassword(request.token(), request.password());
        setTokenCookies(response, tokens);
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Resend an email verification link.")
    @ApiResponse(responseCode = "200", description = "Verification email request processed.")
    @PostMapping("/resend-verification")
    public ResponseEntity<Void> resendVerification(
            @Valid @RequestBody ResendVerificationRequest request
    ) {
        authService.resendVerification(request.email());
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Refresh access and refresh tokens.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Tokens refreshed."),
            @ApiResponse(responseCode = "401", description = "Invalid refresh token.")
    })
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

    @Operation(summary = "Get the currently authenticated user.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Current user returned."),
            @ApiResponse(responseCode = "404", description = "User or organization member not found.")
    })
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

    @Operation(summary = "Accept an organization invitation.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Invitation accepted."),
            @ApiResponse(responseCode = "400", description = "Invalid or expired invitation token.")
    })
    @PostMapping("/accept-invite")
    public ResponseEntity<Void> acceptInvite(
            @Valid @RequestBody AcceptInviteRequest request,
            HttpServletResponse response
    ) {
        TokenPair tokens = authService.acceptInvite(request);
        setTokenCookies(response, tokens);
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Change the current user's password.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Password changed."),
            @ApiResponse(responseCode = "400", description = "Validation error."),
            @ApiResponse(responseCode = "401", description = "Current password is invalid.")
    })
    @PostMapping("/change-password")
    public ResponseEntity<Void> changePassword(
            @Valid @RequestBody ChangePasswordRequest request,
            Authentication authentication
    ) {
        UUID userId = (UUID) authentication.getPrincipal();
        authService.changePassword(userId, request);
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Log out the current user.")
    @ApiResponse(responseCode = "200", description = "User logged out.")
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
