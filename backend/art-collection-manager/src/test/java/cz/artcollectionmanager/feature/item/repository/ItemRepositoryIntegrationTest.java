package cz.artcollectionmanager.feature.item.repository;

import cz.artcollectionmanager.AbstractIntegrationTest;
import cz.artcollectionmanager.feature.collection.model.Collection;
import cz.artcollectionmanager.feature.item.model.Item;
import cz.artcollectionmanager.testutil.TestFixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.time.Year;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class ItemRepositoryIntegrationTest extends AbstractIntegrationTest {

    @Autowired ItemRepository repository;
    @Autowired TestEntityManager em;

    private UUID orgId;
    private Collection rootCollection;

    @BeforeEach
    void seedOrgAndCollection() {
        orgId = em.persistAndFlush(TestFixtures.organization()).getId();
        rootCollection = em.persistAndFlush(TestFixtures.collection(orgId));
        rootCollection.setRootCollectionId(rootCollection.getId());
        em.flush();
    }

    /**
     * Persists a child collection whose rootCollectionId points to {@code rootCollection}.
     * Mirrors what CollectionService does in production.
     */
    private Collection persistChild(Collection parent) {
        Collection child = TestFixtures.subCollection(parent);
        return em.persistAndFlush(child);
    }

    private Item persistItem(String name, Collection collection) {
        return em.persistAndFlush(TestFixtures.itemWithName(orgId, collection, name));
    }

    private Item persistItem(String name, String inventoryNumber, Collection collection) {
        Item item = TestFixtures.itemWithName(orgId, collection, name);
        item.setInventoryNumber(inventoryNumber);
        return em.persistAndFlush(item);
    }

    private void setCreatedAt(Item item, String postgresInterval) {
        em.getEntityManager()
                .createNativeQuery("UPDATE item SET created_at = now() - CAST(:interval AS interval) WHERE id = :id")
                .setParameter("interval", postgresInterval)
                .setParameter("id", item.getId())
                .executeUpdate();
        em.flush();
        em.clear();
    }

    // ── pg_trgm suggest/search ────────────────────────────────────────────────

    @Nested
    @DisplayName("suggest")
    class Suggest {

        @Test
        void matchesByName_caseInsensitive() {
            persistItem("Krajina v lese", rootCollection);

            List<Item> result = repository.suggest(orgId, "KRAJINA");

            assertThat(result).extracting(Item::getName).contains("Krajina v lese");
        }

        @Test
        void stripsCzechDiacritics_inStoredName() {
            persistItem("Pohádka", rootCollection);

            List<Item> result = repository.suggest(orgId, "pohadka");

            assertThat(result).extracting(Item::getName).contains("Pohádka");
        }

        @Test
        void stripsCzechDiacritics_inQuery() {
            persistItem("Pohadka", rootCollection);

            List<Item> result = repository.suggest(orgId, "pohádka");

            assertThat(result).extracting(Item::getName).contains("Pohadka");
        }

        @Test
        void matchesByInventoryNumber() {
            persistItem("Different name", "2026-042", rootCollection);

            List<Item> result = repository.suggest(orgId, "2026-042");

            assertThat(result).extracting(Item::getInventoryNumber).contains("2026-042");
        }

        @Test
        void returnsMaxFiveResults() {
            // Persist 7 similar items; suggest must cap at 5
            for (int i = 0; i < 7; i++) {
                persistItem("Krajina " + i, rootCollection);
            }

            List<Item> result = repository.suggest(orgId, "krajina");

            assertThat(result).hasSize(5);
        }

        @Test
        void orderedBySimilarity() {
            persistItem("Krajina", rootCollection);
            persistItem("Krajinomalba s lesem", rootCollection);

            List<Item> result = repository.suggest(orgId, "krajina");

            assertThat(result).extracting(Item::getName).startsWith("Krajina");
        }

        @Test
        void excludesOtherTenants() {
            UUID otherOrg = em.persistAndFlush(TestFixtures.organization()).getId();
            Collection otherCol = em.persistAndFlush(TestFixtures.collection(otherOrg));
            otherCol.setRootCollectionId(otherCol.getId());
            em.flush();
            em.persistAndFlush(TestFixtures.itemWithName(otherOrg, otherCol, "Krajina cizí"));

            List<Item> result = repository.suggest(orgId, "krajina");

            assertThat(result).isEmpty();
        }
    }

    @Nested
    @DisplayName("search")
    class Search {

        @Test
        void nullQuery_returnsAllPaginatedByCreatedAtDesc() {
            Item older = persistItem("First", rootCollection);
            Item newer = persistItem("Second", rootCollection);
            setCreatedAt(older, "2 days");
            setCreatedAt(newer, "1 day");

            Page<Item> result = repository.search(orgId, null, PageRequest.of(0, 20));

            assertThat(result.getContent()).extracting(Item::getName)
                    .containsExactly("Second", "First");
        }

        @Test
        void withQuery_orderedBySimilarity() {
            persistItem("Krajina", rootCollection);
            persistItem("Krajinomalba s lesem", rootCollection);

            Page<Item> result = repository.search(orgId, "krajina", PageRequest.of(0, 20));

            assertThat(result.getContent()).extracting(Item::getName).startsWith("Krajina");
        }

        @Test
        void emptyResult_whenQueryDoesNotMatch() {
            persistItem("Krajina", rootCollection);

            Page<Item> result = repository.search(orgId, "completely-different", PageRequest.of(0, 20));

            assertThat(result.getContent()).isEmpty();
        }

        @Test
        void respectsPagination() {
            for (int i = 0; i < 5; i++) {
                persistItem("Item " + i, rootCollection);
            }

            Page<Item> page0 = repository.search(orgId, null, PageRequest.of(0, 2));
            Page<Item> page1 = repository.search(orgId, null, PageRequest.of(1, 2));

            assertThat(page0.getContent()).hasSize(2);
            assertThat(page1.getContent()).hasSize(2);
            assertThat(page0.getTotalElements()).isEqualTo(5);
            assertThat(page0.getTotalPages()).isEqualTo(3);
        }

        @Test
        void excludesOtherTenants() {
            UUID otherOrg = em.persistAndFlush(TestFixtures.organization()).getId();
            Collection otherCol = em.persistAndFlush(TestFixtures.collection(otherOrg));
            otherCol.setRootCollectionId(otherCol.getId());
            em.flush();
            em.persistAndFlush(TestFixtures.itemWithName(otherOrg, otherCol, "Other"));
            persistItem("Mine", rootCollection);

            Page<Item> result = repository.search(orgId, null, PageRequest.of(0, 20));

            assertThat(result.getContent()).extracting(Item::getName).containsExactly("Mine");
        }
    }

    // ── Recursive CTE ─────────────────────────────────────────────────────────

    @Nested
    @DisplayName("findByCollectionIdRecursive / countByCollectionIdRecursive")
    class RecursiveCte {

        @Test
        void empty_whenCollectionHasNoItems() {
            List<Item> result = repository.findByCollectionIdRecursive(rootCollection.getId(), orgId);

            assertThat(result).isEmpty();
        }

        @Test
        void includesAllDescendants_inOneQuery() {
            // root → child → grandchild, each with one item
            Collection child = persistChild(rootCollection);
            Collection grandchild = persistChild(child);
            persistItem("Root item", rootCollection);
            persistItem("Child item", child);
            persistItem("Grandchild item", grandchild);

            List<Item> result = repository.findByCollectionIdRecursive(rootCollection.getId(), orgId);

            assertThat(result).extracting(Item::getName)
                    .containsExactlyInAnyOrder("Root item", "Child item", "Grandchild item");
        }

        @Test
        void countMatchesFindResultSize() {
            Collection child = persistChild(rootCollection);
            persistItem("A", rootCollection);
            persistItem("B", child);
            persistItem("C", child);

            long count = repository.countByCollectionIdRecursive(rootCollection.getId(), orgId);

            assertThat(count).isEqualTo(3L);
        }

        @Test
        void excludesOtherTenants() {
            // Other org has same-shape collection with items; must not appear in our recursive query
            UUID otherOrg = em.persistAndFlush(TestFixtures.organization()).getId();
            Collection otherCol = em.persistAndFlush(TestFixtures.collection(otherOrg));
            otherCol.setRootCollectionId(otherCol.getId());
            em.flush();
            em.persistAndFlush(TestFixtures.itemWithName(otherOrg, otherCol, "Other org item"));

            persistItem("Mine", rootCollection);

            List<Item> result = repository.findByCollectionIdRecursive(rootCollection.getId(), orgId);

            assertThat(result).extracting(Item::getName).containsExactly("Mine");
        }

        @Test
        void countItemsRecursiveByOrganizationId_returnsCountsPerCollection() {
            Collection child = persistChild(rootCollection);
            persistItem("A", rootCollection);
            persistItem("B", child);
            persistItem("C", child);

            List<Object[]> rows = repository.countItemsRecursiveByOrganizationId(orgId);

            Map<UUID, Long> counts = rows.stream()
                    .collect(Collectors.toMap(
                            row -> (UUID) row[0],
                            row -> ((Number) row[1]).longValue()
                    ));
            assertThat(counts)
                    .containsEntry(rootCollection.getId(), 3L)
                    .containsEntry(child.getId(), 2L);
        }
    }

    // ── Inventory number ─────────────────────────────────────────────────────

    @Nested
    @DisplayName("existsByOrganizationIdAndInventoryNumberAndIdNot")
    class InventoryConflict {

        @Test
        void true_whenDifferentItemHasSameNumber() {
            Item existing = persistItem("Original", "2026-001", rootCollection);

            boolean exists = repository.existsByOrganizationIdAndInventoryNumberAndIdNot(
                    orgId, "2026-001", new UUID(0, 0));  // sentinel — checks all items

            assertThat(exists).isTrue();
        }

        @Test
        void false_forSameItem_excludingSelf() {
            // Self-exclusion: when updating an item, its own inventory number must not be a conflict
            Item existing = persistItem("Original", "2026-001", rootCollection);

            boolean exists = repository.existsByOrganizationIdAndInventoryNumberAndIdNot(
                    orgId, "2026-001", existing.getId());

            assertThat(exists).isFalse();
        }

        @Test
        void false_forDifferentOrg() {
            UUID otherOrg = em.persistAndFlush(TestFixtures.organization()).getId();
            Collection otherCol = em.persistAndFlush(TestFixtures.collection(otherOrg));
            otherCol.setRootCollectionId(otherCol.getId());
            em.flush();
            Item other = TestFixtures.itemWithName(otherOrg, otherCol, "Other org");
            other.setInventoryNumber("2026-001");
            em.persistAndFlush(other);

            boolean exists = repository.existsByOrganizationIdAndInventoryNumberAndIdNot(
                    orgId, "2026-001", new UUID(0, 0));

            assertThat(exists).isFalse();
        }
    }

    @Nested
    @DisplayName("findMaxInventorySequenceForYear")
    class MaxInventorySequence {

        private final String currentYearPrefix = Year.now().getValue() + "-";

        @Test
        void returnsZero_whenNoItems() {
            int max = repository.findMaxInventorySequenceForYear(orgId, currentYearPrefix);

            assertThat(max).isZero();
        }

        @Test
        void returnsMaxSequence_perYear() {
            persistItem("A", currentYearPrefix + "001", rootCollection);
            persistItem("B", currentYearPrefix + "005", rootCollection);
            persistItem("C", currentYearPrefix + "003", rootCollection);

            int max = repository.findMaxInventorySequenceForYear(orgId, currentYearPrefix);

            assertThat(max).isEqualTo(5);
        }

        @Test
        void ignoresOtherYears() {
            persistItem("Old", "2024-099", rootCollection);
            persistItem("Newer", currentYearPrefix + "001", rootCollection);

            int max = repository.findMaxInventorySequenceForYear(orgId, currentYearPrefix);

            assertThat(max).isEqualTo(1);
        }

        @Test
        void ignoresInvalidFormats() {
            persistItem("Wrong", currentYearPrefix + "ABC", rootCollection);
            persistItem("Wrong2", currentYearPrefix + "001-extra", rootCollection);
            persistItem("Right", currentYearPrefix + "002", rootCollection);

            int max = repository.findMaxInventorySequenceForYear(orgId, currentYearPrefix);

            assertThat(max).isEqualTo(2);
        }

        @Test
        void respectsTenantIsolation() {
            UUID otherOrg = em.persistAndFlush(TestFixtures.organization()).getId();
            Collection otherCol = em.persistAndFlush(TestFixtures.collection(otherOrg));
            otherCol.setRootCollectionId(otherCol.getId());
            em.flush();
            Item otherItem = TestFixtures.itemWithName(otherOrg, otherCol, "Other org");
            otherItem.setInventoryNumber(currentYearPrefix + "999");
            em.persistAndFlush(otherItem);

            int max = repository.findMaxInventorySequenceForYear(orgId, currentYearPrefix);

            assertThat(max).isZero();
        }
    }

    // ── Standard pagination ──────────────────────────────────────────────────

    @Nested
    @DisplayName("findByOrganizationId (paginated)")
    class FindByOrgPaginated {

        @Test
        void returnsAllItems_paginatedByCreatedAtDesc() {
            persistItem("A", rootCollection);
            persistItem("B", rootCollection);

            Page<Item> result = repository.findByOrganizationId(orgId,
                    PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "createdAt")));

            assertThat(result.getContent()).hasSize(2);
        }

        @Test
        void excludesOtherTenants() {
            UUID otherOrg = em.persistAndFlush(TestFixtures.organization()).getId();
            Collection otherCol = em.persistAndFlush(TestFixtures.collection(otherOrg));
            otherCol.setRootCollectionId(otherCol.getId());
            em.flush();
            em.persistAndFlush(TestFixtures.itemWithName(otherOrg, otherCol, "Other"));
            persistItem("Mine", rootCollection);

            Page<Item> result = repository.findByOrganizationId(orgId, PageRequest.of(0, 20));

            assertThat(result.getContent()).extracting(Item::getName).containsExactly("Mine");
        }
    }
}
