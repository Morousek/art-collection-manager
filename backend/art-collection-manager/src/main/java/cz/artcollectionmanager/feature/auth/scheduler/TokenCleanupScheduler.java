package cz.artcollectionmanager.feature.auth.scheduler;

import cz.artcollectionmanager.feature.auth.service.RefreshTokenService;
import cz.artcollectionmanager.feature.auth.service.VerificationTokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TokenCleanupScheduler {

    private final RefreshTokenService refreshTokenService;
    private final VerificationTokenService verificationTokenService;

    @Scheduled(cron = "0 0 3 * * *")
    public void cleanupExpiredAndRevoked() {
        refreshTokenService.cleanupExpiredAndRevoked();
        verificationTokenService.cleanupExpiredAndUsed();
    }
}
