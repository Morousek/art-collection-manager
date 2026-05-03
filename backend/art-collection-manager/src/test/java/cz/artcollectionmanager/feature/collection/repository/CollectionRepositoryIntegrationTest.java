package cz.artcollectionmanager.feature.collection.repository;

import cz.artcollectionmanager.AbstractIntegrationTest;
import cz.artcollectionmanager.feature.collection.model.Collection;
import cz.artcollectionmanager.testutil.TestFixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class CollectionRepositoryIntegrationTest extends AbstractIntegrationTest {

    @Autowired CollectionRepository repository;
    @Autowired TestEntityManager em;

    private UUID orgId;
    private Collection root;

    @BeforeEach
    void seedRootCollection() {
        orgId = em.persistAndFlush(TestFixtures.organization()).getId();
        root = em.persistAndFlush(TestFixtures.collection(orgId));
        root.setRootCollectionId(root.getId());
        em.flush();
    }

    private Collection persistChild(Collection parent) {
        return em.persistAndFlush(TestFixtures.subCollection(parent));
    }

    private Map<UUID, Long> toCountMap(List<Object[]> rows) {
        return rows.stream()
                .collect(Collectors.toMap(
                        row -> (UUID) row[0],
                        row -> ((Number) row[1]).longValue()
                ));
    }

    @Nested
    @DisplayName("countChildrenByOrganizationId")
    class CountChildrenByOrganizationId {

        @Test
        void returnsEmpty_whenCollectionHasNoChildren() {
            List<Object[]> rows = repository.countChildrenByOrganizationId(orgId);

            assertThat(rows).isEmpty();
        }

        @Test
        void countsDirectChildrenOnly() {
            Collection childA = persistChild(root);
            Collection childB = persistChild(root);
            Collection grandchild = persistChild(childA);

            Map<UUID, Long> counts = toCountMap(repository.countChildrenByOrganizationId(orgId));

            assertThat(counts)
                    .containsEntry(root.getId(), 2L)
                    .containsEntry(childA.getId(), 1L)
                    .doesNotContainKey(childB.getId())
                    .doesNotContainKey(grandchild.getId());
        }

        @Test
        void returnsCountsForMultipleParents() {
            Collection childA = persistChild(root);
            Collection childB = persistChild(root);
            persistChild(childA);
            persistChild(childA);
            persistChild(childB);

            Map<UUID, Long> counts = toCountMap(repository.countChildrenByOrganizationId(orgId));

            assertThat(counts)
                    .containsEntry(root.getId(), 2L)
                    .containsEntry(childA.getId(), 2L)
                    .containsEntry(childB.getId(), 1L);
        }

        @Test
        void excludesOtherOrganizations() {
            Collection child = persistChild(root);

            UUID otherOrgId = em.persistAndFlush(TestFixtures.organization()).getId();
            Collection otherRoot = em.persistAndFlush(TestFixtures.collection(otherOrgId));
            otherRoot.setRootCollectionId(otherRoot.getId());
            em.flush();
            em.persistAndFlush(TestFixtures.subCollection(otherRoot));

            Map<UUID, Long> counts = toCountMap(repository.countChildrenByOrganizationId(orgId));

            assertThat(counts)
                    .containsEntry(root.getId(), 1L)
                    .doesNotContainKey(child.getId())
                    .doesNotContainKey(otherRoot.getId());
        }
    }
}
