package cz.artcollectionmanager.feature.loan.repository;

import cz.artcollectionmanager.AbstractIntegrationTest;
import cz.artcollectionmanager.feature.account.model.Organization;
import cz.artcollectionmanager.feature.counterparty.model.Counterparty;
import cz.artcollectionmanager.feature.loan.model.Loan;
import cz.artcollectionmanager.feature.loan.model.LoanType;
import cz.artcollectionmanager.testutil.TestFixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class LoanRepositoryIntegrationTest extends AbstractIntegrationTest {

    @Autowired LoanRepository repository;
    @Autowired TestEntityManager em;

    private static final LocalDate TODAY = LocalDate.now();

    private Organization org;
    private Counterparty counterparty;

    @BeforeEach
    void seedOrgAndCounterparty() {
        org = em.persistAndFlush(TestFixtures.organization());
        counterparty = em.persistAndFlush(TestFixtures.counterparty(org.getId()));
    }

    private Loan persist(LoanType type, LocalDate expectedReturnAt, LocalDate returnedAt) {
        return em.persistAndFlush(TestFixtures.loan(org.getId(), counterparty,
                type, TODAY.minusDays(7), expectedReturnAt, returnedAt));
    }

    private Page<Loan> findByStatus(String status, LoanType type) {
        return repository.findAll(org.getId(), type, status, TODAY, PageRequest.of(0, 20));
    }

    @Nested
    @DisplayName("Status filtering")
    class StatusFiltering {

        @Test
        void active_excludesReturnedAndOverdue() {
            Loan active = persist(LoanType.OUTGOING, TODAY.plusDays(5), null);
            persist(LoanType.OUTGOING, TODAY.plusDays(5), TODAY);          // returned
            persist(LoanType.OUTGOING, TODAY.minusDays(1), null);          // overdue

            Page<Loan> result = findByStatus("ACTIVE", null);

            assertThat(result.getContent()).extracting(Loan::getId).containsExactly(active.getId());
        }

        @Test
        void overdue_includesOnlyExpiredUnreturned() {
            Loan overdue = persist(LoanType.OUTGOING, TODAY.minusDays(1), null);
            persist(LoanType.OUTGOING, TODAY.minusDays(1), TODAY);          // returned (not overdue)
            persist(LoanType.OUTGOING, TODAY.plusDays(5), null);            // active

            Page<Loan> result = findByStatus("OVERDUE", null);

            assertThat(result.getContent()).extracting(Loan::getId).containsExactly(overdue.getId());
        }

        @Test
        void returned_includesOnlyReturned() {
            Loan returned = persist(LoanType.OUTGOING, TODAY.plusDays(5), TODAY.minusDays(1));
            persist(LoanType.OUTGOING, TODAY.plusDays(5), null);            // active
            persist(LoanType.OUTGOING, TODAY.minusDays(1), null);           // overdue

            Page<Loan> result = findByStatus("RETURNED", null);

            assertThat(result.getContent()).extracting(Loan::getId).containsExactly(returned.getId());
        }

        @Test
        void boundary_expectedReturnAtToday_isActive() {
            // Edge: today is NOT before today → still ACTIVE (l.expectedReturnAt >= today)
            Loan loanDueToday = persist(LoanType.OUTGOING, TODAY, null);

            Page<Loan> active = findByStatus("ACTIVE", null);
            Page<Loan> overdue = findByStatus("OVERDUE", null);

            assertThat(active.getContent()).extracting(Loan::getId).contains(loanDueToday.getId());
            assertThat(overdue.getContent()).isEmpty();
        }

        @Test
        void boundary_expectedReturnAtYesterday_isOverdue() {
            Loan loanDueYesterday = persist(LoanType.OUTGOING, TODAY.minusDays(1), null);

            Page<Loan> overdue = findByStatus("OVERDUE", null);

            assertThat(overdue.getContent()).extracting(Loan::getId).contains(loanDueYesterday.getId());
        }

        @Test
        void nullExpectedReturnAt_isAlwaysActive_neverOverdue() {
            Loan openEnded = persist(LoanType.OUTGOING, null, null);

            assertThat(findByStatus("ACTIVE", null).getContent())
                    .extracting(Loan::getId).contains(openEnded.getId());
            assertThat(findByStatus("OVERDUE", null).getContent()).isEmpty();
        }

        @Test
        void filterByLoanType_combinedWithStatus() {
            Loan outgoingActive = persist(LoanType.OUTGOING, TODAY.plusDays(5), null);
            Loan incomingActive = persist(LoanType.INCOMING, TODAY.plusDays(5), null);

            Page<Loan> outgoing = findByStatus("ACTIVE", LoanType.OUTGOING);
            Page<Loan> incoming = findByStatus("ACTIVE", LoanType.INCOMING);

            assertThat(outgoing.getContent()).extracting(Loan::getId).containsExactly(outgoingActive.getId());
            assertThat(incoming.getContent()).extracting(Loan::getId).containsExactly(incomingActive.getId());
        }

        @Test
        void nullStatus_returnsAllRegardlessOfState() {
            persist(LoanType.OUTGOING, TODAY.plusDays(5), null);
            persist(LoanType.OUTGOING, TODAY.plusDays(5), TODAY);
            persist(LoanType.OUTGOING, TODAY.minusDays(1), null);

            Page<Loan> result = findByStatus(null, null);

            assertThat(result.getContent()).hasSize(3);
        }

        @Test
        void excludesOtherTenants() {
            Organization otherOrg = em.persistAndFlush(TestFixtures.organization());
            Counterparty otherCp = em.persistAndFlush(TestFixtures.counterparty(otherOrg.getId()));
            em.persistAndFlush(TestFixtures.loan(otherOrg.getId(), otherCp,
                    LoanType.OUTGOING, TODAY.minusDays(7), TODAY.plusDays(5), null));
            persist(LoanType.OUTGOING, TODAY.plusDays(5), null);  // ours

            Page<Loan> result = findByStatus("ACTIVE", null);

            assertThat(result.getContent()).hasSize(1);
            assertThat(result.getContent().getFirst().getOrganizationId()).isEqualTo(org.getId());
        }
    }

    @Nested
    @DisplayName("findByCounterpartyId")
    class FindByCounterpartyId {

        @Test
        void returnsLoansForCounterparty_orderedByLoanedAtDesc() {
            Loan older = em.persistAndFlush(TestFixtures.loan(org.getId(), counterparty,
                    LoanType.OUTGOING, TODAY.minusDays(30), null, null));
            Loan newer = em.persistAndFlush(TestFixtures.loan(org.getId(), counterparty,
                    LoanType.OUTGOING, TODAY.minusDays(1), null, null));

            var result = repository.findByCounterpartyId(counterparty.getId(), org.getId());

            assertThat(result).extracting(Loan::getId).containsExactly(newer.getId(), older.getId());
        }

        @Test
        void excludesOtherTenants() {
            Organization otherOrg = em.persistAndFlush(TestFixtures.organization());
            // Other org has its OWN counterparty (FKs require it), but cross-tenant query must be empty
            Counterparty otherCp = em.persistAndFlush(TestFixtures.counterparty(otherOrg.getId()));
            em.persistAndFlush(TestFixtures.loan(otherOrg.getId(), otherCp,
                    LoanType.OUTGOING, TODAY.minusDays(1), null, null));

            // Looking up by other org's counterparty under our orgId returns nothing.
            assertThat(repository.findByCounterpartyId(otherCp.getId(), org.getId())).isEmpty();
        }

        @Test
        void empty_whenNoLoansForCounterparty() {
            assertThat(repository.findByCounterpartyId(counterparty.getId(), org.getId())).isEmpty();
        }
    }

    @Nested
    @DisplayName("existsByCounterpartyId")
    class ExistsByCounterpartyId {

        @Test
        void true_whenLoansExist() {
            persist(LoanType.OUTGOING, null, null);

            assertThat(repository.existsByCounterpartyId(counterparty.getId())).isTrue();
        }

        @Test
        void false_whenNoLoans() {
            assertThat(repository.existsByCounterpartyId(counterparty.getId())).isFalse();
        }
    }
}
