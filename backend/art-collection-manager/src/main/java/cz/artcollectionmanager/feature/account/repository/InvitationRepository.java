package cz.artcollectionmanager.feature.account.repository;

import cz.artcollectionmanager.feature.account.model.Invitation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InvitationRepository extends JpaRepository<Invitation, UUID> {

    Optional<Invitation> findByTokenHash(String tokenHash);

    boolean existsByEmailAndOrganizationIdAndUsedFalseAndExpiresAtAfter(String email, UUID organizationId, Instant now);

    @Query("SELECT i FROM Invitation i WHERE i.organization.id = :organizationId AND i.used = false AND i.expiresAt > :now")
    List<Invitation> findPendingByOrganizationId(@Param("organizationId") UUID organizationId, @Param("now") Instant now);

    @Modifying
    @Query("DELETE FROM Invitation i WHERE i.used = true OR i.expiresAt < :now")
    void deleteAllExpiredOrUsed(@Param("now") Instant now);
}
