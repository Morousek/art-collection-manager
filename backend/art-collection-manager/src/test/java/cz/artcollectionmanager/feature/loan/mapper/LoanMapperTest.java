package cz.artcollectionmanager.feature.loan.mapper;

import cz.artcollectionmanager.feature.collection.model.Collection;
import cz.artcollectionmanager.feature.collection.model.CollectionType;
import cz.artcollectionmanager.feature.counterparty.mapper.CounterpartyMapper;
import cz.artcollectionmanager.feature.counterparty.model.Counterparty;
import cz.artcollectionmanager.feature.counterparty.model.CounterpartyType;
import cz.artcollectionmanager.feature.item.model.Item;
import cz.artcollectionmanager.feature.loan.dto.ItemLoanSummaryResponse;
import cz.artcollectionmanager.feature.loan.dto.LoanListItemResponse;
import cz.artcollectionmanager.feature.loan.dto.LoanResponse;
import cz.artcollectionmanager.feature.loan.model.Loan;
import cz.artcollectionmanager.feature.loan.model.LoanItem;
import cz.artcollectionmanager.feature.loan.model.LoanStatus;
import cz.artcollectionmanager.feature.loan.model.LoanType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class LoanMapperTest {

    LoanMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = new LoanMapper(new CounterpartyMapper());
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private static Counterparty counterparty() {
        return Counterparty.builder()
                .id(UUID.randomUUID())
                .organizationId(UUID.randomUUID())
                .name("Národní galerie")
                .type(CounterpartyType.ORGANIZATION)
                .build();
    }

    private static Loan.LoanBuilder loan() {
        UUID id = UUID.randomUUID();
        return Loan.builder()
                .id(id)
                .organizationId(UUID.randomUUID())
                .counterparty(counterparty())
                .loanType(LoanType.OUTGOING)
                .loanedAt(LocalDate.now().minusDays(7));
    }

    private static LoanItem loanItem(Loan loan, String itemName, LocalDate returnedAt) {
        UUID collectionId = UUID.randomUUID();
        Collection collection = Collection.builder()
                .id(collectionId)
                .name("Sbírka A")
                .type(CollectionType.ARTWORK)
                .organizationId(loan.getOrganizationId())
                .rootCollectionId(collectionId)
                .build();
        Item item = Item.builder()
                .id(UUID.randomUUID())
                .organizationId(loan.getOrganizationId())
                .name(itemName)
                .collection(collection)
                .build();
        return LoanItem.builder()
                .id(UUID.randomUUID())
                .loan(loan)
                .item(item)
                .returnedAt(returnedAt)
                .notes(null)
                .build();
    }

    // ── computeStatus ─────────────────────────────────────────────────────────

    @Nested
    @DisplayName("computeStatus")
    class ComputeStatus {

        @Test
        void returnsReturned_whenReturnedAtIsSet() {
            Loan loan = loan().returnedAt(LocalDate.now()).build();
            assertThat(mapper.computeStatus(loan)).isEqualTo(LoanStatus.RETURNED);
        }

        @Test
        void returnsActive_whenReturnedAtNull_andExpectedReturnAtNull() {
            Loan loan = loan().returnedAt(null).expectedReturnAt(null).build();
            assertThat(mapper.computeStatus(loan)).isEqualTo(LoanStatus.ACTIVE);
        }

        @Test
        void returnsActive_whenExpectedReturnAtIsToday() {
            // Boundary: today is NOT before today → still ACTIVE
            Loan loan = loan().returnedAt(null).expectedReturnAt(LocalDate.now()).build();
            assertThat(mapper.computeStatus(loan)).isEqualTo(LoanStatus.ACTIVE);
        }

        @Test
        void returnsActive_whenExpectedReturnAtIsTomorrow() {
            Loan loan = loan().returnedAt(null).expectedReturnAt(LocalDate.now().plusDays(1)).build();
            assertThat(mapper.computeStatus(loan)).isEqualTo(LoanStatus.ACTIVE);
        }

        @Test
        void returnsOverdue_whenExpectedReturnAtIsYesterday() {
            // Boundary: yesterday IS before today → OVERDUE
            Loan loan = loan().returnedAt(null).expectedReturnAt(LocalDate.now().minusDays(1)).build();
            assertThat(mapper.computeStatus(loan)).isEqualTo(LoanStatus.OVERDUE);
        }

        @Test
        void returnsReturned_evenIfPastDueDate() {
            // RETURNED takes priority over OVERDUE — returned loan is never overdue
            Loan loan = loan()
                    .returnedAt(LocalDate.now())
                    .expectedReturnAt(LocalDate.now().minusDays(30))
                    .build();
            assertThat(mapper.computeStatus(loan)).isEqualTo(LoanStatus.RETURNED);
        }
    }

    // ── toResponse ────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("toResponse")
    class ToResponse {

        @Test
        void mapsAllFields_includingItems() {
            LocalDate loaned = LocalDate.now().minusDays(30);
            LocalDate expected = LocalDate.now().plusDays(60);
            Loan loan = loan()
                    .loanType(LoanType.INCOMING)
                    .loanedAt(loaned)
                    .expectedReturnAt(expected)
                    .returnedAt(null)
                    .purpose("Výstava")
                    .notes("Křehké")
                    .build();
            LoanItem li1 = loanItem(loan, "Obraz A", null);
            LoanItem li2 = loanItem(loan, "Obraz B", LocalDate.now().minusDays(1));

            LoanResponse response = mapper.toResponse(loan, List.of(li1, li2));

            assertThat(response.id()).isEqualTo(loan.getId());
            assertThat(response.loanType()).isEqualTo(LoanType.INCOMING);
            assertThat(response.status()).isEqualTo(LoanStatus.ACTIVE);
            assertThat(response.counterparty().id()).isEqualTo(loan.getCounterparty().getId());
            assertThat(response.counterparty().name()).isEqualTo("Národní galerie");
            assertThat(response.loanedAt()).isEqualTo(loaned);
            assertThat(response.expectedReturnAt()).isEqualTo(expected);
            assertThat(response.returnedAt()).isNull();
            assertThat(response.purpose()).isEqualTo("Výstava");
            assertThat(response.notes()).isEqualTo("Křehké");
            assertThat(response.items()).hasSize(2);
            assertThat(response.items().get(0).itemName()).isEqualTo("Obraz A");
            assertThat(response.items().get(0).returnedAt()).isNull();
            assertThat(response.items().get(1).itemName()).isEqualTo("Obraz B");
            assertThat(response.items().get(1).returnedAt()).isEqualTo(LocalDate.now().minusDays(1));
        }

        @Test
        void mapsEmptyItemsList() {
            Loan loan = loan().build();
            LoanResponse response = mapper.toResponse(loan, List.of());
            assertThat(response.items()).isEmpty();
        }

        @Test
        void mapsLoanItem_includesItemAndCollectionData() {
            Loan loan = loan().build();
            LoanItem li = loanItem(loan, "Krajina", null);

            LoanResponse response = mapper.toResponse(loan, List.of(li));

            assertThat(response.items()).hasSize(1);
            assertThat(response.items().getFirst().itemId()).isEqualTo(li.getItem().getId());
            assertThat(response.items().getFirst().itemName()).isEqualTo("Krajina");
            assertThat(response.items().getFirst().collectionName()).isEqualTo("Sbírka A");
        }
    }

    // ── toListItemResponse ────────────────────────────────────────────────────

    @Nested
    @DisplayName("toListItemResponse")
    class ToListItemResponse {

        @Test
        void mapsCorrectItemCount() {
            Loan loan = loan().build();
            LoanListItemResponse response = mapper.toListItemResponse(loan, 5);
            assertThat(response.itemCount()).isEqualTo(5);
            assertThat(response.id()).isEqualTo(loan.getId());
            assertThat(response.loanType()).isEqualTo(LoanType.OUTGOING);
        }

        @Test
        void usesSummaryCounterparty_notFullResponse() {
            // Summary contains only id/name/type — no email/phone/note even if set on entity.
            Loan loan = loan().build();
            loan.getCounterparty().setEmail("contact@example.com");
            loan.getCounterparty().setPhone("+420123456789");

            LoanListItemResponse response = mapper.toListItemResponse(loan, 0);

            assertThat(response.counterparty().id()).isEqualTo(loan.getCounterparty().getId());
            assertThat(response.counterparty().name()).isEqualTo("Národní galerie");
            assertThat(response.counterparty().type()).isEqualTo(CounterpartyType.ORGANIZATION);
        }

        @Test
        void includesComputedStatus() {
            Loan loan = loan().expectedReturnAt(LocalDate.now().minusDays(2)).returnedAt(null).build();
            LoanListItemResponse response = mapper.toListItemResponse(loan, 1);
            assertThat(response.status()).isEqualTo(LoanStatus.OVERDUE);
        }
    }

    // ── toItemLoanSummaryResponse ─────────────────────────────────────────────

    @Nested
    @DisplayName("toItemLoanSummaryResponse")
    class ToItemLoanSummaryResponse {

        @Test
        void extractsLoanItemReturnedAt_separatelyFromLoanReturnedAt() {
            // Loan still open (returnedAt=null), but this specific item has been returned individually.
            Loan loan = loan().returnedAt(null).build();
            LocalDate itemReturned = LocalDate.now().minusDays(3);
            LoanItem li = loanItem(loan, "Obraz", itemReturned);

            ItemLoanSummaryResponse response = mapper.toItemLoanSummaryResponse(li);

            assertThat(response.itemReturnedAt()).isEqualTo(itemReturned);
            assertThat(response.status()).isEqualTo(LoanStatus.ACTIVE);
        }

        @Test
        void mapsAllLoanFields() {
            LocalDate loaned = LocalDate.now().minusDays(15);
            LocalDate expected = LocalDate.now().plusDays(45);
            Loan loan = loan()
                    .loanType(LoanType.OUTGOING)
                    .loanedAt(loaned)
                    .expectedReturnAt(expected)
                    .build();
            LoanItem li = loanItem(loan, "Obraz", null);

            ItemLoanSummaryResponse response = mapper.toItemLoanSummaryResponse(li);

            assertThat(response.id()).isEqualTo(loan.getId());
            assertThat(response.loanType()).isEqualTo(LoanType.OUTGOING);
            assertThat(response.loanedAt()).isEqualTo(loaned);
            assertThat(response.expectedReturnAt()).isEqualTo(expected);
            assertThat(response.itemReturnedAt()).isNull();
            assertThat(response.counterparty().name()).isEqualTo("Národní galerie");
        }
    }
}
