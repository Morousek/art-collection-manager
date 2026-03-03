package cz.artcollectionmanager.feature.auth.repository;

import cz.artcollectionmanager.feature.auth.model.VerificationToken;
import cz.artcollectionmanager.feature.auth.model.VerificationTokenType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface VerificationTokenRepository extends JpaRepository<VerificationToken, UUID> {

    Optional<VerificationToken> findByTokenHash(String tokenHash);

    @Modifying
    @Query("DELETE FROM VerificationToken t WHERE t.used = true OR t.expiresAt < :now")
    void deleteAllExpiredOrUsed(@Param("now") Instant now);

    @Modifying
    @Query("DELETE FROM VerificationToken t WHERE t.user.id = :userId AND t.type = :type AND t.used = false")
    void deleteAllUnusedByUserIdAndType(@Param("userId") UUID userId, @Param("type") VerificationTokenType type);
}
