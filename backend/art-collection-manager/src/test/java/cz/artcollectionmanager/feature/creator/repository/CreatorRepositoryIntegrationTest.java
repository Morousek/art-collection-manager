package cz.artcollectionmanager.feature.creator.repository;

import cz.artcollectionmanager.AbstractIntegrationTest;
import cz.artcollectionmanager.feature.creator.model.Creator;
import cz.artcollectionmanager.testutil.TestFixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class CreatorRepositoryIntegrationTest extends AbstractIntegrationTest {

    @Autowired CreatorRepository repository;
    @Autowired TestEntityManager em;

    private UUID orgId;

    @BeforeEach
    void seedOrganization() {
        orgId = em.persistAndFlush(TestFixtures.organization()).getId();
    }

    private Creator persistCreator(String name) {
        return em.persistAndFlush(TestFixtures.creator(orgId, name));
    }

    private Creator persistCreator(UUID organizationId, String name) {
        return em.persistAndFlush(TestFixtures.creator(organizationId, name));
    }

    @Nested
    @DisplayName("suggest")
    class Suggest {

        @Test
        void matchesByNameCaseInsensitive() {
            persistCreator("Alfons Mucha");

            List<Creator> result = repository.suggest(orgId, "MUCHA");

            assertThat(result).extracting(Creator::getName).contains("Alfons Mucha");
        }

        @Test
        void matchesStoredNameWithoutCzechDiacritics() {
            persistCreator("Jiří Kolář");

            List<Creator> result = repository.suggest(orgId, "jiri kolar");

            assertThat(result).extracting(Creator::getName).contains("Jiří Kolář");
        }

        @Test
        void matchesAccentedQueryAgainstUnaccentedName() {
            persistCreator("Jiri Kolar");

            List<Creator> result = repository.suggest(orgId, "jiří kolář");

            assertThat(result).extracting(Creator::getName).contains("Jiri Kolar");
        }

        @Test
        void returnsMaxFiveResults() {
            for (int i = 0; i < 7; i++) {
                persistCreator("Krajinar " + i);
            }

            List<Creator> result = repository.suggest(orgId, "krajinar");

            assertThat(result).hasSize(5);
        }

        @Test
        void orderedBySimilarity() {
            persistCreator("Mucha");
            persistCreator("Alfons Mucha");

            List<Creator> result = repository.suggest(orgId, "mucha");

            assertThat(result).extracting(Creator::getName).startsWith("Mucha");
        }

        @Test
        void excludesOtherTenants() {
            UUID otherOrgId = em.persistAndFlush(TestFixtures.organization()).getId();
            persistCreator(otherOrgId, "Alfons Mucha");

            List<Creator> result = repository.suggest(orgId, "mucha");

            assertThat(result).isEmpty();
        }
    }

    @Nested
    @DisplayName("search")
    class Search {

        @Test
        void nullQueryReturnsAllOrderedByName() {
            persistCreator("Zdeněk Sýkora");
            persistCreator("Alfons Mucha");
            persistCreator("Toyen");

            Page<Creator> result = repository.search(orgId, null, PageRequest.of(0, 20));

            assertThat(result.getContent()).extracting(Creator::getName)
                    .containsExactly("Alfons Mucha", "Toyen", "Zdeněk Sýkora");
        }

        @Test
        void withQueryOrderedBySimilarity() {
            persistCreator("Mucha");
            persistCreator("Alfons Mucha");

            Page<Creator> result = repository.search(orgId, "mucha", PageRequest.of(0, 20));

            assertThat(result.getContent()).extracting(Creator::getName).startsWith("Mucha");
        }

        @Test
        void supportsPagination() {
            for (int i = 0; i < 5; i++) {
                persistCreator("Autor " + i);
            }

            Page<Creator> firstPage = repository.search(orgId, null, PageRequest.of(0, 2));
            Page<Creator> secondPage = repository.search(orgId, null, PageRequest.of(1, 2));

            assertThat(firstPage.getContent()).hasSize(2);
            assertThat(secondPage.getContent()).hasSize(2);
            assertThat(firstPage.getTotalElements()).isEqualTo(5);
            assertThat(firstPage.getTotalPages()).isEqualTo(3);
        }

        @Test
        void excludesOtherTenants() {
            UUID otherOrgId = em.persistAndFlush(TestFixtures.organization()).getId();
            persistCreator(otherOrgId, "Other tenant author");
            persistCreator("Mine");

            Page<Creator> result = repository.search(orgId, null, PageRequest.of(0, 20));

            assertThat(result.getContent()).extracting(Creator::getName).containsExactly("Mine");
        }
    }
}
