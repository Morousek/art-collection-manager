package cz.artcollectionmanager.feature.auth.service;

import cz.artcollectionmanager.feature.account.model.User;
import cz.artcollectionmanager.feature.auth.exception.VerificationTokenExpiredException;
import cz.artcollectionmanager.feature.auth.exception.VerificationTokenUsedException;
import cz.artcollectionmanager.feature.auth.model.VerificationToken;
import cz.artcollectionmanager.feature.auth.model.VerificationTokenType;
import cz.artcollectionmanager.feature.auth.repository.VerificationTokenRepository;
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
import java.util.UUID;

@Service
public class VerificationTokenService {

    private final VerificationTokenRepository repository;
    private final long emailTokenExpirationHours;
    private final long passwordResetTokenExpirationHours;

    public VerificationTokenService(
            VerificationTokenRepository repository,
            @Value("${app.verification.email-token-expiration-hours}") long emailTokenExpirationHours,
            @Value("${app.verification.password-reset-token-expiration-hours}") long passwordResetTokenExpirationHours
    ) {
        this.repository = repository;
        this.emailTokenExpirationHours = emailTokenExpirationHours;
        this.passwordResetTokenExpirationHours = passwordResetTokenExpirationHours;
    }

    @Transactional
    public String issue(User user, VerificationTokenType type) {
        repository.deleteAllUnusedByUserIdAndType(user.getId(), type);

        String rawToken = generateRawToken();
        long expirationHours = type == VerificationTokenType.EMAIL_VERIFICATION
                ? emailTokenExpirationHours
                : passwordResetTokenExpirationHours;

        VerificationToken token = VerificationToken.builder()
                .user(user)
                .tokenHash(hash(rawToken))
                .type(type)
                .expiresAt(Instant.now().plus(Duration.ofHours(expirationHours)))
                .build();
        repository.save(token);
        return rawToken;
    }

    @Transactional
    public VerificationToken validate(String rawToken, VerificationTokenType expectedType) {
        VerificationToken token = repository.findByTokenHash(hash(rawToken))
                .filter(t -> t.getType() == expectedType)
                .orElseThrow(VerificationTokenExpiredException::new);

        if (token.isUsed()) {
            throw new VerificationTokenUsedException();
        }
        if (token.isExpired()) {
            throw new VerificationTokenExpiredException();
        }
        return token;
    }

    @Transactional
    public void consume(VerificationToken token) {
        token.setUsed(true);
        repository.save(token);
    }

    @Transactional
    public void cleanupExpiredAndUsed() {
        repository.deleteAllExpiredOrUsed(Instant.now());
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
