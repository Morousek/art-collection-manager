package cz.artcollectionmanager.feature.account.service;

import cz.artcollectionmanager.feature.account.exception.InvitationExpiredException;
import cz.artcollectionmanager.feature.account.exception.InvitationNotFoundException;
import cz.artcollectionmanager.feature.account.model.Invitation;
import cz.artcollectionmanager.feature.account.model.Organization;
import cz.artcollectionmanager.feature.account.model.Role;
import cz.artcollectionmanager.feature.account.repository.InvitationRepository;
import cz.artcollectionmanager.feature.account.dto.PendingInvitationResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class InvitationService {

    private final InvitationRepository invitationRepository;

    @Value("${app.verification.invitation-expiration-hours}")
    private long invitationExpirationHours;

    @Transactional
    public String issue(String email, Organization organization, Role role) {
        String rawToken = generateRawToken();

        Invitation invitation = Invitation.builder()
                .email(email)
                .organization(organization)
                .role(role)
                .tokenHash(hash(rawToken))
                .expiresAt(Instant.now().plus(Duration.ofHours(invitationExpirationHours)))
                .build();
        invitationRepository.save(invitation);
        return rawToken;
    }

    @Transactional(readOnly = true)
    public Invitation validate(String rawToken) {
        Invitation invitation = invitationRepository.findByTokenHash(hash(rawToken))
                .orElseThrow(InvitationNotFoundException::new);

        if (invitation.isUsed() || invitation.isExpired()) {
            throw new InvitationExpiredException();
        }
        return invitation;
    }

    @Transactional
    public void consume(Invitation invitation) {
        invitation.setUsed(true);
        invitationRepository.save(invitation);
    }

    @Transactional
    public void cleanupExpiredAndUsed() {
        invitationRepository.deleteAllExpiredOrUsed(Instant.now());
    }

    public boolean pendingInvitationExists(String email, Organization organization) {
        return invitationRepository.existsByEmailAndOrganizationIdAndUsedFalseAndExpiresAtAfter(
                email, organization.getId(), Instant.now());
    }

    @Transactional(readOnly = true)
    public List<PendingInvitationResponse> getPending(UUID organizationId) {
        return invitationRepository.findPendingByOrganizationId(organizationId, Instant.now()).stream()
                .map(i -> new PendingInvitationResponse(i.getId(), i.getEmail(), i.getRole().name(), i.getExpiresAt()))
                .toList();
    }

    @Transactional
    public void cancel(UUID invitationId, UUID organizationId) {
        Invitation invitation = invitationRepository.findById(invitationId)
                .filter(i -> i.getOrganization().getId().equals(organizationId))
                .orElseThrow(InvitationNotFoundException::new);
        invitationRepository.delete(invitation);
    }

    // ── Private ───────────────────────────────────────────────────────────────

    private String generateRawToken() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hash(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(token.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(hashBytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
