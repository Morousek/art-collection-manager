package cz.artcollectionmanager.feature.loan.repository;

import cz.artcollectionmanager.AbstractIntegrationTest;
import cz.artcollectionmanager.feature.collection.model.Collection;
import cz.artcollectionmanager.feature.counterparty.model.Counterparty;
import cz.artcollectionmanager.feature.item.model.Item;
import cz.artcollectionmanager.feature.loan.model.Loan;
import cz.artcollectionmanager.feature.loan.model.LoanItem;
import cz.artcollectionmanager.feature.loan.model.LoanType;
import cz.artcollectionmanager.testutil.TestFixtures;
import jakarta.persistence.EntityManager;
import org.hibernate.Session;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class LoanItemRepositoryIntegrationTest extends AbstractIntegrationTest {

    @Autowired LoanItemRepository repository;
    @Autowired TestEntityManager em;

    /**
     * Persists the boilerplate org → counterparty → collection → item chain
     * needed before any loan can be persisted.
     */
    private TestSetup setup() {
        var org = em.persistAndFlush(TestFixtures.organization());
        var counterparty = em.persistAndFlush(TestFixtures.counterparty(org.getId()));
        Collection collection = TestFixtures.collection(org.getId());
        collection = em.persistAndFlush(collection);
        // rootCollectionId is normally set by service; mirror that here
        collection.setRootCollectionId(collection.getId());
        em.flush();
        var item = em.persistAndFlush(TestFixtures.item(org.getId(), collection));
        return new TestSetup(org.getId(), counterparty, collection, item);
    }

    private record TestSetup(UUID orgId, Counterparty counterparty, Collection collection, Item item) {}

    private Loan persistLoan(TestSetup s, LoanType type, LocalDate returnedAt) {
        return em.persistAndFlush(TestFixtures.loan(s.orgId(), s.counterparty(),
                type, LocalDate.now().minusDays(5), null, returnedAt));
    }

    private LoanItem persistLoanItem(Loan loan, Item item, LocalDate itemReturnedAt) {
        return em.persistAndFlush(TestFixtures.loanItem(loan, item, itemReturnedAt));
    }

    // ── existsActiveLoanOfType ────────────────────────────────────────────────

    @Nested
    @DisplayName("existsActiveLoanOfType")
    class ExistsActiveLoanOfType {

        @Test
        void true_whenItemHasActiveOutgoing() {
            TestSetup s = setup();
            Loan loan = persistLoan(s, LoanType.OUTGOING, null);
            persistLoanItem(loan, s.item(), null);

            assertThat(repository.existsActiveLoanOfType(s.item().getId(), LoanType.OUTGOING)).isTrue();
        }

        @Test
        void false_whenAllOutgoingReturned() {
            TestSetup s = setup();
            Loan loan = persistLoan(s, LoanType.OUTGOING, LocalDate.now());
            persistLoanItem(loan, s.item(), LocalDate.now());

            assertThat(repository.existsActiveLoanOfType(s.item().getId(), LoanType.OUTGOING)).isFalse();
        }

        @Test
        void false_whenOnlyIncoming() {
            TestSetup s = setup();
            Loan loan = persistLoan(s, LoanType.INCOMING, null);
            persistLoanItem(loan, s.item(), null);

            assertThat(repository.existsActiveLoanOfType(s.item().getId(), LoanType.OUTGOING)).isFalse();
        }

        @Test
        void false_whenLoanReturnedButLoanItemReturnedAtNull() {
            // Edge case: loan globally closed but a loan item slipped through with returnedAt=null.
            // Both conditions in the query must hold (li.returnedAt IS NULL AND l.returnedAt IS NULL).
            TestSetup s = setup();
            Loan loan = persistLoan(s, LoanType.OUTGOING, LocalDate.now());
            persistLoanItem(loan, s.item(), null);

            assertThat(repository.existsActiveLoanOfType(s.item().getId(), LoanType.OUTGOING)).isFalse();
        }

        @Test
        void false_forItemWithNoLoans() {
            TestSetup s = setup();
            assertThat(repository.existsActiveLoanOfType(s.item().getId(), LoanType.OUTGOING)).isFalse();
        }
    }

    // ── existsAnyActiveLoan ───────────────────────────────────────────────────

    @Nested
    @DisplayName("existsAnyActiveLoan")
    class ExistsAnyActiveLoan {

        @Test
        void true_whenOutgoingActive() {
            TestSetup s = setup();
            Loan loan = persistLoan(s, LoanType.OUTGOING, null);
            persistLoanItem(loan, s.item(), null);

            assertThat(repository.existsAnyActiveLoan(s.item().getId())).isTrue();
        }

        @Test
        void true_whenIncomingActive() {
            TestSetup s = setup();
            Loan loan = persistLoan(s, LoanType.INCOMING, null);
            persistLoanItem(loan, s.item(), null);

            assertThat(repository.existsAnyActiveLoan(s.item().getId())).isTrue();
        }

        @Test
        void false_whenAllReturned() {
            TestSetup s = setup();
            Loan loan = persistLoan(s, LoanType.OUTGOING, LocalDate.now());
            persistLoanItem(loan, s.item(), LocalDate.now());

            assertThat(repository.existsAnyActiveLoan(s.item().getId())).isFalse();
        }

        @Test
        void false_forItemWithNoLoans() {
            TestSetup s = setup();
            assertThat(repository.existsAnyActiveLoan(s.item().getId())).isFalse();
        }
    }

    // ── findByItemIdWithLoan (JOIN FETCH) ─────────────────────────────────────

    @Nested
    @DisplayName("findByItemIdWithLoan")
    class FindByItemIdWithLoan {

        @Test
        void eagerlyLoadsLoanAndCounterparty_noLazyHits() {
            TestSetup s = setup();
            Loan loan = persistLoan(s, LoanType.OUTGOING, null);
            persistLoanItem(loan, s.item(), null);
            em.clear();  // detach so subsequent reads are real DB hits

            Statistics stats = em.getEntityManager().unwrap(Session.class).getSessionFactory().getStatistics();
            stats.clear();
            stats.setStatisticsEnabled(true);

            List<LoanItem> result = repository.findByItemIdWithLoan(s.item().getId(), s.orgId());

            // Touch eagerly fetched fields — should NOT trigger additional SELECTs
            long queriesBefore = stats.getPrepareStatementCount();
            assertThat(result).hasSize(1);
            assertThat(result.getFirst().getLoan().getCounterparty().getName()).isNotBlank();
            long queriesAfter = stats.getPrepareStatementCount();

            assertThat(queriesAfter).isEqualTo(queriesBefore);
        }

        @Test
        void orderedByLoanedAtDesc() {
            TestSetup s = setup();
            Loan older = em.persistAndFlush(TestFixtures.loan(s.orgId(), s.counterparty(),
                    LoanType.OUTGOING, LocalDate.now().minusDays(30), null, LocalDate.now().minusDays(5)));
            persistLoanItem(older, s.item(), LocalDate.now().minusDays(5));
            Loan newer = persistLoan(s, LoanType.OUTGOING, null);
            persistLoanItem(newer, s.item(), null);

            List<LoanItem> result = repository.findByItemIdWithLoan(s.item().getId(), s.orgId());

            assertThat(result).hasSize(2);
            assertThat(result.get(0).getLoan().getId()).isEqualTo(newer.getId());
            assertThat(result.get(1).getLoan().getId()).isEqualTo(older.getId());
        }

        @Test
        void excludesOtherTenants() {
            TestSetup s = setup();
            TestSetup other = setup();
            Loan loan = persistLoan(other, LoanType.OUTGOING, null);
            persistLoanItem(loan, other.item(), null);

            List<LoanItem> result = repository.findByItemIdWithLoan(other.item().getId(), s.orgId());

            assertThat(result).isEmpty();
        }

        @Test
        void empty_whenItemHasNoLoans() {
            TestSetup s = setup();
            assertThat(repository.findByItemIdWithLoan(s.item().getId(), s.orgId())).isEmpty();
        }
    }

    // ── countByLoanIds ────────────────────────────────────────────────────────

    @Nested
    @DisplayName("countByLoanIds")
    class CountByLoanIds {

        @Test
        void empty_whenIdListEmpty() {
            assertThat(repository.countByLoanIds(List.of())).isEmpty();
        }

        @Test
        void aggregatesCorrectly_perLoan() {
            TestSetup s = setup();
            Loan loan1 = persistLoan(s, LoanType.OUTGOING, null);
            Loan loan2 = persistLoan(s, LoanType.OUTGOING, null);
            // 3 items in loan1, 1 in loan2
            Item item2 = em.persistAndFlush(TestFixtures.item(s.orgId(), s.collection()));
            Item item3 = em.persistAndFlush(TestFixtures.item(s.orgId(), s.collection()));
            Item item4 = em.persistAndFlush(TestFixtures.item(s.orgId(), s.collection()));
            persistLoanItem(loan1, s.item(), null);
            persistLoanItem(loan1, item2, null);
            persistLoanItem(loan1, item3, null);
            persistLoanItem(loan2, item4, null);

            List<Object[]> rows = repository.countByLoanIds(List.of(loan1.getId(), loan2.getId()));

            Map<UUID, Long> counts = rows.stream()
                    .collect(Collectors.toMap(
                            row -> (UUID) row[0],
                            row -> ((Number) row[1]).longValue()
                    ));
            assertThat(counts)
                    .containsExactlyInAnyOrderEntriesOf(Map.of(
                            loan1.getId(), 3L,
                            loan2.getId(), 1L
                    ));
        }

        @Test
        void omitsLoansWithNoItems() {
            TestSetup s = setup();
            Loan emptyLoan = persistLoan(s, LoanType.OUTGOING, null);

            List<Object[]> rows = repository.countByLoanIds(List.of(emptyLoan.getId()));

            assertThat(rows).isEmpty();
        }
    }

    // Hibernate Statistics access (for JOIN FETCH verification)
    private static EntityManager unwrap(TestEntityManager em) {
        return em.getEntityManager();
    }
}
