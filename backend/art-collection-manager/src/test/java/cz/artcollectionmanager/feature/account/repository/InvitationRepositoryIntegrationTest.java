package cz.artcollectionmanager.feature.account.repository;

import cz.artcollectionmanager.AbstractIntegrationTest;
import cz.artcollectionmanager.feature.account.model.Invitation;
import cz.artcollectionmanager.feature.account.model.Organization;
import cz.artcollectionmanager.feature.account.model.Role;
import cz.artcollectionmanager.testutil.TestFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class InvitationRepositoryIntegrationTest extends AbstractIntegrationTest {

    @Autowired InvitationRepository repository;
    @Autowired TestEntityManager em;

    private Organization persistOrg() {
        return em.persistAndFlush(TestFixtures.organization());
    }

    @Nested
    @DisplayName("existsByEmailAndOrganizationIdAndUsedFalseAndExpiresAtAfter")
    class PendingExists {

        @Test
        void true_forUnusedNonExpiredInvitation() {
            Organization org = persistOrg();
            em.persistAndFlush(TestFixtures.invitation(org, "invited@example.com",
                    Role.EMPLOYEE, false, Instant.now().plusSeconds(3600)));

            boolean result = repository.existsByEmailAndOrganizationIdAndUsedFalseAndExpiresAtAfter(
                    "invited@example.com", org.getId(), Instant.now());

            assertThat(result).isTrue();
        }

        @Test
        void false_forUsedInvitation() {
            // Used invitations are no longer pending.
            Organization org = persistOrg();
            em.persistAndFlush(TestFixtures.invitation(org, "invited@example.com",
                    Role.EMPLOYEE, true, Instant.now().plusSeconds(3600)));

            boolean result = repository.existsByEmailAndOrganizationIdAndUsedFalseAndExpiresAtAfter(
                    "invited@example.com", org.getId(), Instant.now());

            assertThat(result).isFalse();
        }

        @Test
        void false_forExpiredInvitation() {
            // Expired invitations are no longer pending.
            Organization org = persistOrg();
            em.persistAndFlush(TestFixtures.invitation(org, "invited@example.com",
                    Role.EMPLOYEE, false, Instant.now().minusSeconds(60)));

            boolean result = repository.existsByEmailAndOrganizationIdAndUsedFalseAndExpiresAtAfter(
                    "invited@example.com", org.getId(), Instant.now());

            assertThat(result).isFalse();
        }

        @Test
        void false_forDifferentOrg() {
            Organization org1 = persistOrg();
            Organization org2 = persistOrg();
            em.persistAndFlush(TestFixtures.invitation(org1, "invited@example.com",
                    Role.EMPLOYEE, false, Instant.now().plusSeconds(3600)));

            boolean result = repository.existsByEmailAndOrganizationIdAndUsedFalseAndExpiresAtAfter(
                    "invited@example.com", org2.getId(), Instant.now());

            assertThat(result).isFalse();
        }

        @Test
        void false_forDifferentEmail() {
            Organization org = persistOrg();
            em.persistAndFlush(TestFixtures.invitation(org, "invited@example.com",
                    Role.EMPLOYEE, false, Instant.now().plusSeconds(3600)));

            boolean result = repository.existsByEmailAndOrganizationIdAndUsedFalseAndExpiresAtAfter(
                    "other@example.com", org.getId(), Instant.now());

            assertThat(result).isFalse();
        }

        @Test
        void false_whenNoInvitationsExist() {
            Organization org = persistOrg();

            boolean result = repository.existsByEmailAndOrganizationIdAndUsedFalseAndExpiresAtAfter(
                    "anyone@example.com", org.getId(), Instant.now());

            assertThat(result).isFalse();
        }
    }

    @Nested
    @DisplayName("findPendingByOrganizationId")
    class FindPending {

        @Test
        void returnsOnlyPendingInvitations() {
            Organization org = persistOrg();
            Invitation pending1 = em.persistAndFlush(TestFixtures.invitation(
                    org, "a@example.com", Role.EMPLOYEE, false, Instant.now().plusSeconds(3600)));
            Invitation pending2 = em.persistAndFlush(TestFixtures.invitation(
                    org, "b@example.com", Role.ADMIN, false, Instant.now().plusSeconds(7200)));

            List<Invitation> result = repository.findPendingByOrganizationId(org.getId(), Instant.now());

            assertThat(result).extracting(Invitation::getId)
                    .containsExactlyInAnyOrder(pending1.getId(), pending2.getId());
        }

        @Test
        void excludesUsedInvitations() {
            Organization org = persistOrg();
            em.persistAndFlush(TestFixtures.invitation(
                    org, "used@example.com", Role.EMPLOYEE, true, Instant.now().plusSeconds(3600)));

            List<Invitation> result = repository.findPendingByOrganizationId(org.getId(), Instant.now());

            assertThat(result).isEmpty();
        }

        @Test
        void excludesExpiredInvitations() {
            Organization org = persistOrg();
            em.persistAndFlush(TestFixtures.invitation(
                    org, "expired@example.com", Role.EMPLOYEE, false, Instant.now().minusSeconds(60)));

            List<Invitation> result = repository.findPendingByOrganizationId(org.getId(), Instant.now());

            assertThat(result).isEmpty();
        }

        @Test
        void excludesOtherOrganizations() {
            Organization org1 = persistOrg();
            Organization org2 = persistOrg();
            em.persistAndFlush(TestFixtures.invitation(
                    org2, "other@example.com", Role.EMPLOYEE, false, Instant.now().plusSeconds(3600)));

            List<Invitation> result = repository.findPendingByOrganizationId(org1.getId(), Instant.now());

            assertThat(result).isEmpty();
        }
    }

    @Nested
    @DisplayName("deleteAllExpiredOrUsed")
    class Cleanup {

        @Test
        void deletesUsedAndExpired_keepsPending() {
            Organization org = persistOrg();
            Invitation pending = em.persistAndFlush(TestFixtures.invitation(
                    org, "pending@example.com", Role.EMPLOYEE, false, Instant.now().plusSeconds(3600)));
            em.persistAndFlush(TestFixtures.invitation(
                    org, "used@example.com", Role.EMPLOYEE, true, Instant.now().plusSeconds(3600)));
            em.persistAndFlush(TestFixtures.invitation(
                    org, "expired@example.com", Role.EMPLOYEE, false, Instant.now().minusSeconds(60)));

            repository.deleteAllExpiredOrUsed(Instant.now());
            em.flush();
            em.clear();

            List<Invitation> remaining = repository.findAll();
            assertThat(remaining).extracting(Invitation::getId).containsExactly(pending.getId());
        }
    }
}
