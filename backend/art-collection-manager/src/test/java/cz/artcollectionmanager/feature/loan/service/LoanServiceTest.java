package cz.artcollectionmanager.feature.loan.service;

import cz.artcollectionmanager.common.dto.PageResponse;
import cz.artcollectionmanager.common.tenant.TenantContext;
import cz.artcollectionmanager.feature.collection.model.Collection;
import cz.artcollectionmanager.feature.collection.model.CollectionType;
import cz.artcollectionmanager.feature.counterparty.exception.CounterpartyNotFoundException;
import cz.artcollectionmanager.feature.counterparty.mapper.CounterpartyMapper;
import cz.artcollectionmanager.feature.counterparty.model.Counterparty;
import cz.artcollectionmanager.feature.counterparty.model.CounterpartyType;
import cz.artcollectionmanager.feature.counterparty.repository.CounterpartyRepository;
import cz.artcollectionmanager.feature.item.exception.ItemNotFoundException;
import cz.artcollectionmanager.feature.item.model.Item;
import cz.artcollectionmanager.feature.item.repository.ItemRepository;
import cz.artcollectionmanager.feature.loan.dto.CreateLoanItemRequest;
import cz.artcollectionmanager.feature.loan.dto.CreateLoanRequest;
import cz.artcollectionmanager.feature.loan.dto.ItemLoanSummaryResponse;
import cz.artcollectionmanager.feature.loan.dto.LoanListItemResponse;
import cz.artcollectionmanager.feature.loan.dto.LoanResponse;
import cz.artcollectionmanager.feature.loan.dto.ReturnLoanRequest;
import cz.artcollectionmanager.feature.loan.dto.UpdateLoanRequest;
import cz.artcollectionmanager.feature.loan.exception.ItemAlreadyOnLoanException;
import cz.artcollectionmanager.feature.loan.exception.ItemNotAvailableException;
import cz.artcollectionmanager.feature.loan.exception.LoanAlreadyClosedException;
import cz.artcollectionmanager.feature.loan.exception.LoanItemNotFoundException;
import cz.artcollectionmanager.feature.loan.exception.LoanNotFoundException;
import cz.artcollectionmanager.feature.loan.mapper.LoanMapper;
import cz.artcollectionmanager.feature.loan.model.Loan;
import cz.artcollectionmanager.feature.loan.model.LoanItem;
import cz.artcollectionmanager.feature.loan.model.LoanType;
import cz.artcollectionmanager.feature.loan.repository.LoanItemRepository;
import cz.artcollectionmanager.feature.loan.repository.LoanRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LoanServiceTest {

    @Mock LoanRepository loanRepository;
    @Mock LoanItemRepository loanItemRepository;
    @Mock CounterpartyRepository counterpartyRepository;
    @Mock ItemRepository itemRepository;
    @Spy CounterpartyMapper counterpartyMapper = new CounterpartyMapper();
    @Spy LoanMapper loanMapper = new LoanMapper(counterpartyMapper);
    @InjectMocks LoanService service;

    static final UUID TENANT = UUID.randomUUID();

    @BeforeEach
    void setTenant() {
        TenantContext.set(TENANT);
    }

    @AfterEach
    void clearTenant() {
        TenantContext.clear();
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private static Counterparty counterparty(UUID id) {
        return Counterparty.builder()
                .id(id)
                .organizationId(TENANT)
                .name("Galerie")
                .type(CounterpartyType.ORGANIZATION)
                .build();
    }

    private static Item item(UUID id) {
        UUID collectionId = UUID.randomUUID();
        Collection collection = Collection.builder()
                .id(collectionId)
                .name("Sbírka")
                .type(CollectionType.ARTWORK)
                .organizationId(TENANT)
                .rootCollectionId(collectionId)
                .build();
        return Item.builder()
                .id(id)
                .organizationId(TENANT)
                .name("Obraz")
                .collection(collection)
                .build();
    }

    private static Loan loan(UUID id, LoanType type) {
        return Loan.builder()
                .id(id)
                .organizationId(TENANT)
                .counterparty(counterparty(UUID.randomUUID()))
                .loanType(type)
                .loanedAt(LocalDate.now().minusDays(5))
                .items(new ArrayList<>())
                .build();
    }

    private static LoanItem loanItem(Loan loan, UUID itemId, LocalDate returnedAt) {
        return LoanItem.builder()
                .id(UUID.randomUUID())
                .loan(loan)
                .item(item(itemId))
                .returnedAt(returnedAt)
                .build();
    }

    // ── GetAll ────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("getAll")
    class GetAll {

        @Test
        void returnsEmptyPage_whenNoLoans() {
            Pageable pageable = PageRequest.of(0, 20);
            when(loanRepository.findAll(eq(TENANT), eq(null), eq(null), any(LocalDate.class), eq(pageable)))
                    .thenReturn(Page.empty(pageable));

            PageResponse<LoanListItemResponse> result = service.getAll(null, null, pageable);

            assertThat(result.content()).isEmpty();
            // Critical: empty IDs must not trigger the batch count query
            verify(loanItemRepository, never()).countByLoanIds(anyList());
        }

        @Test
        void returnsPage_withItemCounts_fromBatchQuery() {
            Pageable pageable = PageRequest.of(0, 20);
            UUID loan1Id = UUID.randomUUID();
            UUID loan2Id = UUID.randomUUID();
            Loan l1 = loan(loan1Id, LoanType.OUTGOING);
            Loan l2 = loan(loan2Id, LoanType.INCOMING);
            when(loanRepository.findAll(eq(TENANT), eq(null), eq(null), any(LocalDate.class), eq(pageable)))
                    .thenReturn(new PageImpl<>(List.of(l1, l2), pageable, 2));
            when(loanItemRepository.countByLoanIds(List.of(loan1Id, loan2Id)))
                    .thenReturn(List.of(
                            new Object[]{loan1Id, 3L},
                            new Object[]{loan2Id, 1L}
                    ));

            PageResponse<LoanListItemResponse> result = service.getAll(null, null, pageable);

            assertThat(result.content()).hasSize(2);
            assertThat(result.content().get(0).itemCount()).isEqualTo(3);
            assertThat(result.content().get(1).itemCount()).isEqualTo(1);
        }

        @Test
        void usesZeroCount_whenLoanIdNotInBatchResult() {
            // Robustness — loan with no items shouldn't blow up
            Pageable pageable = PageRequest.of(0, 20);
            UUID loanId = UUID.randomUUID();
            when(loanRepository.findAll(eq(TENANT), any(), any(), any(LocalDate.class), eq(pageable)))
                    .thenReturn(new PageImpl<>(List.of(loan(loanId, LoanType.OUTGOING)), pageable, 1));
            when(loanItemRepository.countByLoanIds(List.of(loanId))).thenReturn(List.of());

            PageResponse<LoanListItemResponse> result = service.getAll(null, null, pageable);

            assertThat(result.content().getFirst().itemCount()).isZero();
        }

        @Test
        void passesFilters_toRepository() {
            Pageable pageable = PageRequest.of(0, 20);
            when(loanRepository.findAll(eq(TENANT), eq(LoanType.OUTGOING), eq("ACTIVE"),
                    any(LocalDate.class), eq(pageable)))
                    .thenReturn(Page.empty(pageable));

            service.getAll(LoanType.OUTGOING, "ACTIVE", pageable);

            verify(loanRepository).findAll(eq(TENANT), eq(LoanType.OUTGOING), eq("ACTIVE"),
                    any(LocalDate.class), eq(pageable));
        }
    }

    // ── GetById ───────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("getById")
    class GetById {

        @Test
        void returnsResponse_withItems() {
            UUID loanId = UUID.randomUUID();
            Loan loan = loan(loanId, LoanType.OUTGOING);
            LoanItem li = loanItem(loan, UUID.randomUUID(), null);
            when(loanRepository.findByIdAndOrganizationId(loanId, TENANT)).thenReturn(Optional.of(loan));
            when(loanItemRepository.findByLoanId(loanId)).thenReturn(List.of(li));

            LoanResponse response = service.getById(loanId);

            assertThat(response.id()).isEqualTo(loanId);
            assertThat(response.items()).hasSize(1);
        }

        @Test
        void throwsLoanNotFound_whenWrongTenant() {
            UUID loanId = UUID.randomUUID();
            when(loanRepository.findByIdAndOrganizationId(loanId, TENANT)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.getById(loanId))
                    .isInstanceOf(LoanNotFoundException.class);
        }
    }

    // ── GetByItem ─────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("getByItem")
    class GetByItem {

        @Test
        void returnsLoanSummariesForItem() {
            UUID itemId = UUID.randomUUID();
            Loan loan = loan(UUID.randomUUID(), LoanType.OUTGOING);
            LoanItem li = loanItem(loan, itemId, null);
            when(loanItemRepository.findByItemIdWithLoan(itemId, TENANT)).thenReturn(List.of(li));

            List<ItemLoanSummaryResponse> result = service.getByItem(itemId);

            assertThat(result).hasSize(1);
            assertThat(result.getFirst().id()).isEqualTo(loan.getId());
        }

        @Test
        void returnsEmptyList_whenItemHasNoLoans() {
            UUID itemId = UUID.randomUUID();
            when(loanItemRepository.findByItemIdWithLoan(itemId, TENANT)).thenReturn(List.of());

            assertThat(service.getByItem(itemId)).isEmpty();
        }
    }

    // ── GetByCounterparty ─────────────────────────────────────────────────────

    @Nested
    @DisplayName("getByCounterparty")
    class GetByCounterparty {

        @Test
        void returnsLoans_withItemCounts() {
            UUID cpId = UUID.randomUUID();
            UUID loanId = UUID.randomUUID();
            Loan loan = loan(loanId, LoanType.OUTGOING);
            when(loanRepository.findByCounterpartyId(cpId, TENANT)).thenReturn(List.of(loan));
            when(loanItemRepository.countByLoanIds(List.of(loanId)))
                    .thenReturn(List.<Object[]>of(new Object[]{loanId, 4L}));

            List<LoanListItemResponse> result = service.getByCounterparty(cpId);

            assertThat(result).hasSize(1);
            assertThat(result.getFirst().itemCount()).isEqualTo(4);
        }

        @Test
        void returnsEmptyList_andSkipsBatchQuery_whenNoLoans() {
            UUID cpId = UUID.randomUUID();
            when(loanRepository.findByCounterpartyId(cpId, TENANT)).thenReturn(List.of());

            assertThat(service.getByCounterparty(cpId)).isEmpty();
            verify(loanItemRepository, never()).countByLoanIds(anyList());
        }
    }

    // ── Create ────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("create")
    class Create {

        @Test
        void createsLoan_withSingleItem() {
            UUID cpId = UUID.randomUUID();
            UUID itemId = UUID.randomUUID();
            when(counterpartyRepository.findByIdAndOrganizationId(cpId, TENANT))
                    .thenReturn(Optional.of(counterparty(cpId)));
            when(itemRepository.findByIdAndOrganizationId(itemId, TENANT))
                    .thenReturn(Optional.of(item(itemId)));
            when(loanItemRepository.existsActiveLoanOfType(itemId, LoanType.OUTGOING)).thenReturn(false);
            when(loanRepository.save(any(Loan.class))).thenAnswer(inv -> inv.getArgument(0));

            CreateLoanRequest request = new CreateLoanRequest(
                    cpId, LoanType.OUTGOING, LocalDate.now(), LocalDate.now().plusDays(30),
                    "Výstava", "Pozor křehké",
                    List.of(new CreateLoanItemRequest(itemId, "položka 1"))
            );

            LoanResponse response = service.create(request);

            assertThat(response.items()).hasSize(1);
            assertThat(response.loanType()).isEqualTo(LoanType.OUTGOING);
        }

        @Test
        void persistsLoanWithCorrectFields() {
            UUID cpId = UUID.randomUUID();
            UUID itemId = UUID.randomUUID();
            when(counterpartyRepository.findByIdAndOrganizationId(cpId, TENANT))
                    .thenReturn(Optional.of(counterparty(cpId)));
            when(itemRepository.findByIdAndOrganizationId(itemId, TENANT))
                    .thenReturn(Optional.of(item(itemId)));
            when(loanItemRepository.existsActiveLoanOfType(itemId, LoanType.OUTGOING)).thenReturn(false);
            ArgumentCaptor<Loan> captor = ArgumentCaptor.forClass(Loan.class);
            when(loanRepository.save(captor.capture())).thenAnswer(inv -> inv.getArgument(0));

            LocalDate loaned = LocalDate.now();
            LocalDate expected = LocalDate.now().plusDays(60);
            service.create(new CreateLoanRequest(
                    cpId, LoanType.OUTGOING, loaned, expected, "Výstava", "Notes",
                    List.of(new CreateLoanItemRequest(itemId, null))
            ));

            Loan saved = captor.getValue();
            assertThat(saved.getOrganizationId()).isEqualTo(TENANT);
            assertThat(saved.getCounterparty().getId()).isEqualTo(cpId);
            assertThat(saved.getLoanType()).isEqualTo(LoanType.OUTGOING);
            assertThat(saved.getLoanedAt()).isEqualTo(loaned);
            assertThat(saved.getExpectedReturnAt()).isEqualTo(expected);
            assertThat(saved.getPurpose()).isEqualTo("Výstava");
            assertThat(saved.getNotes()).isEqualTo("Notes");
            assertThat(saved.getItems()).hasSize(1);
            assertThat(saved.getItems().getFirst().getItem().getId()).isEqualTo(itemId);
        }

        @Test
        void throwsCounterpartyNotFound_whenWrongTenant() {
            UUID cpId = UUID.randomUUID();
            when(counterpartyRepository.findByIdAndOrganizationId(cpId, TENANT)).thenReturn(Optional.empty());

            CreateLoanRequest request = new CreateLoanRequest(
                    cpId, LoanType.OUTGOING, LocalDate.now(), null, null, null,
                    List.of(new CreateLoanItemRequest(UUID.randomUUID(), null))
            );

            assertThatThrownBy(() -> service.create(request))
                    .isInstanceOf(CounterpartyNotFoundException.class);
            verify(loanRepository, never()).save(any());
        }

        @Test
        void throwsItemNotFound_whenItemBelongsToOtherTenant() {
            UUID cpId = UUID.randomUUID();
            UUID itemId = UUID.randomUUID();
            when(counterpartyRepository.findByIdAndOrganizationId(cpId, TENANT))
                    .thenReturn(Optional.of(counterparty(cpId)));
            when(itemRepository.findByIdAndOrganizationId(itemId, TENANT)).thenReturn(Optional.empty());

            CreateLoanRequest request = new CreateLoanRequest(
                    cpId, LoanType.OUTGOING, LocalDate.now(), null, null, null,
                    List.of(new CreateLoanItemRequest(itemId, null))
            );

            assertThatThrownBy(() -> service.create(request))
                    .isInstanceOf(ItemNotFoundException.class);
            verify(loanRepository, never()).save(any());
        }

        @Test
        void blocksOutgoing_whenItemAlreadyOnOutgoingLoan() {
            UUID cpId = UUID.randomUUID();
            UUID itemId = UUID.randomUUID();
            when(counterpartyRepository.findByIdAndOrganizationId(cpId, TENANT))
                    .thenReturn(Optional.of(counterparty(cpId)));
            when(itemRepository.findByIdAndOrganizationId(itemId, TENANT))
                    .thenReturn(Optional.of(item(itemId)));
            when(loanItemRepository.existsActiveLoanOfType(itemId, LoanType.OUTGOING)).thenReturn(true);

            CreateLoanRequest request = new CreateLoanRequest(
                    cpId, LoanType.OUTGOING, LocalDate.now(), null, null, null,
                    List.of(new CreateLoanItemRequest(itemId, null))
            );

            assertThatThrownBy(() -> service.create(request))
                    .isInstanceOf(ItemAlreadyOnLoanException.class);
            verify(loanRepository, never()).save(any());
        }

        @Test
        void allowsOutgoing_whenItemHasOnlyReturnedOutgoing() {
            UUID cpId = UUID.randomUUID();
            UUID itemId = UUID.randomUUID();
            when(counterpartyRepository.findByIdAndOrganizationId(cpId, TENANT))
                    .thenReturn(Optional.of(counterparty(cpId)));
            when(itemRepository.findByIdAndOrganizationId(itemId, TENANT))
                    .thenReturn(Optional.of(item(itemId)));
            // Returned loans are not "active" — service must allow new OUTGOING
            when(loanItemRepository.existsActiveLoanOfType(itemId, LoanType.OUTGOING)).thenReturn(false);
            when(loanRepository.save(any(Loan.class))).thenAnswer(inv -> inv.getArgument(0));

            assertThat(service.create(new CreateLoanRequest(
                    cpId, LoanType.OUTGOING, LocalDate.now(), null, null, null,
                    List.of(new CreateLoanItemRequest(itemId, null))
            ))).isNotNull();
        }

        @Test
        void blocksIncoming_whenItemHasAnyActiveLoan() {
            UUID cpId = UUID.randomUUID();
            UUID itemId = UUID.randomUUID();
            when(counterpartyRepository.findByIdAndOrganizationId(cpId, TENANT))
                    .thenReturn(Optional.of(counterparty(cpId)));
            when(itemRepository.findByIdAndOrganizationId(itemId, TENANT))
                    .thenReturn(Optional.of(item(itemId)));
            when(loanItemRepository.existsAnyActiveLoan(itemId)).thenReturn(true);

            CreateLoanRequest request = new CreateLoanRequest(
                    cpId, LoanType.INCOMING, LocalDate.now(), null, null, null,
                    List.of(new CreateLoanItemRequest(itemId, null))
            );

            assertThatThrownBy(() -> service.create(request))
                    .isInstanceOf(ItemNotAvailableException.class);
            verify(loanRepository, never()).save(any());
        }

        @Test
        void allowsIncoming_whenItemHasNoActiveLoan() {
            UUID cpId = UUID.randomUUID();
            UUID itemId = UUID.randomUUID();
            when(counterpartyRepository.findByIdAndOrganizationId(cpId, TENANT))
                    .thenReturn(Optional.of(counterparty(cpId)));
            when(itemRepository.findByIdAndOrganizationId(itemId, TENANT))
                    .thenReturn(Optional.of(item(itemId)));
            when(loanItemRepository.existsAnyActiveLoan(itemId)).thenReturn(false);
            when(loanRepository.save(any(Loan.class))).thenAnswer(inv -> inv.getArgument(0));

            assertThat(service.create(new CreateLoanRequest(
                    cpId, LoanType.INCOMING, LocalDate.now(), null, null, null,
                    List.of(new CreateLoanItemRequest(itemId, null))
            ))).isNotNull();
        }

        @Test
        void allowsSubLoan_outgoingAfterIncoming() {
            // INCOMING → OUTGOING sub-loan: gallery received item, then lends it onward.
            // Service uses existsActiveLoanOfType(OUTGOING) for OUTGOING — checks only OUTGOING side,
            // so an existing active INCOMING does not block creating an OUTGOING sub-loan.
            UUID cpId = UUID.randomUUID();
            UUID itemId = UUID.randomUUID();
            when(counterpartyRepository.findByIdAndOrganizationId(cpId, TENANT))
                    .thenReturn(Optional.of(counterparty(cpId)));
            when(itemRepository.findByIdAndOrganizationId(itemId, TENANT))
                    .thenReturn(Optional.of(item(itemId)));
            when(loanItemRepository.existsActiveLoanOfType(itemId, LoanType.OUTGOING)).thenReturn(false);
            when(loanRepository.save(any(Loan.class))).thenAnswer(inv -> inv.getArgument(0));

            assertThat(service.create(new CreateLoanRequest(
                    cpId, LoanType.OUTGOING, LocalDate.now(), null, null, null,
                    List.of(new CreateLoanItemRequest(itemId, null))
            ))).isNotNull();
        }

        @Test
        void createsLoan_withMultipleItems() {
            UUID cpId = UUID.randomUUID();
            UUID itemA = UUID.randomUUID();
            UUID itemB = UUID.randomUUID();
            when(counterpartyRepository.findByIdAndOrganizationId(cpId, TENANT))
                    .thenReturn(Optional.of(counterparty(cpId)));
            when(itemRepository.findByIdAndOrganizationId(itemA, TENANT)).thenReturn(Optional.of(item(itemA)));
            when(itemRepository.findByIdAndOrganizationId(itemB, TENANT)).thenReturn(Optional.of(item(itemB)));
            when(loanItemRepository.existsActiveLoanOfType(any(), eq(LoanType.OUTGOING))).thenReturn(false);
            when(loanRepository.save(any(Loan.class))).thenAnswer(inv -> inv.getArgument(0));

            LoanResponse response = service.create(new CreateLoanRequest(
                    cpId, LoanType.OUTGOING, LocalDate.now(), null, null, null,
                    List.of(new CreateLoanItemRequest(itemA, null), new CreateLoanItemRequest(itemB, null))
            ));

            assertThat(response.items()).hasSize(2);
        }
    }

    // ── Update ────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("update")
    class Update {

        @Test
        void updatesAllowedFields_andReturnsResponseWithItems() {
            UUID loanId = UUID.randomUUID();
            Loan loan = loan(loanId, LoanType.OUTGOING);
            LoanItem li = loanItem(loan, UUID.randomUUID(), null);
            when(loanRepository.findByIdAndOrganizationId(loanId, TENANT)).thenReturn(Optional.of(loan));
            when(loanRepository.save(loan)).thenReturn(loan);
            when(loanItemRepository.findByLoanId(loanId)).thenReturn(List.of(li));

            LocalDate newExpected = LocalDate.now().plusDays(90);
            LoanResponse response = service.update(loanId,
                    new UpdateLoanRequest(newExpected, "Nový účel", "Nové poznámky"));

            assertThat(loan.getExpectedReturnAt()).isEqualTo(newExpected);
            assertThat(loan.getPurpose()).isEqualTo("Nový účel");
            assertThat(loan.getNotes()).isEqualTo("Nové poznámky");
            assertThat(response.items()).hasSize(1);
        }

        @Test
        void doesNotChangeLoanType_orLoanedAt_orCounterparty() {
            // Update has no fields for these — verify they remain untouched
            UUID loanId = UUID.randomUUID();
            Loan loan = loan(loanId, LoanType.INCOMING);
            LocalDate originalLoanedAt = loan.getLoanedAt();
            UUID originalCpId = loan.getCounterparty().getId();
            when(loanRepository.findByIdAndOrganizationId(loanId, TENANT)).thenReturn(Optional.of(loan));
            when(loanRepository.save(loan)).thenReturn(loan);
            when(loanItemRepository.findByLoanId(loanId)).thenReturn(List.of());

            service.update(loanId, new UpdateLoanRequest(null, "x", "y"));

            assertThat(loan.getLoanType()).isEqualTo(LoanType.INCOMING);
            assertThat(loan.getLoanedAt()).isEqualTo(originalLoanedAt);
            assertThat(loan.getCounterparty().getId()).isEqualTo(originalCpId);
        }

        @Test
        void throwsLoanNotFound_whenWrongTenant() {
            UUID loanId = UUID.randomUUID();
            when(loanRepository.findByIdAndOrganizationId(loanId, TENANT)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.update(loanId, new UpdateLoanRequest(null, null, null)))
                    .isInstanceOf(LoanNotFoundException.class);
        }
    }

    // ── ReturnLoan ────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("returnLoan")
    class ReturnLoan {

        @Test
        void setsReturnedAtToToday_whenRequestDateNull() {
            UUID loanId = UUID.randomUUID();
            Loan loan = loan(loanId, LoanType.OUTGOING);
            when(loanRepository.findByIdAndOrganizationId(loanId, TENANT)).thenReturn(Optional.of(loan));
            when(loanItemRepository.findByLoanId(loanId)).thenReturn(List.of());
            when(loanRepository.save(loan)).thenReturn(loan);

            service.returnLoan(loanId, new ReturnLoanRequest(null));

            assertThat(loan.getReturnedAt()).isEqualTo(LocalDate.now());
        }

        @Test
        void setsReturnedAtToRequestedDate_whenProvided() {
            UUID loanId = UUID.randomUUID();
            Loan loan = loan(loanId, LoanType.OUTGOING);
            when(loanRepository.findByIdAndOrganizationId(loanId, TENANT)).thenReturn(Optional.of(loan));
            when(loanItemRepository.findByLoanId(loanId)).thenReturn(List.of());
            when(loanRepository.save(loan)).thenReturn(loan);

            LocalDate explicit = LocalDate.now().minusDays(2);
            service.returnLoan(loanId, new ReturnLoanRequest(explicit));

            assertThat(loan.getReturnedAt()).isEqualTo(explicit);
        }

        @Test
        void marksAllUnreturnedItems_withSameDate() {
            UUID loanId = UUID.randomUUID();
            Loan loan = loan(loanId, LoanType.OUTGOING);
            LoanItem li1 = loanItem(loan, UUID.randomUUID(), null);
            LoanItem li2 = loanItem(loan, UUID.randomUUID(), null);
            when(loanRepository.findByIdAndOrganizationId(loanId, TENANT)).thenReturn(Optional.of(loan));
            when(loanItemRepository.findByLoanId(loanId)).thenReturn(List.of(li1, li2));
            when(loanRepository.save(loan)).thenReturn(loan);

            LocalDate returnDate = LocalDate.now();
            service.returnLoan(loanId, new ReturnLoanRequest(returnDate));

            assertThat(li1.getReturnedAt()).isEqualTo(returnDate);
            assertThat(li2.getReturnedAt()).isEqualTo(returnDate);
            verify(loanItemRepository).saveAll(List.of(li1, li2));
        }

        @Test
        void doesNotOverwriteAlreadyReturnedItems() {
            // Items returned earlier (partial return) keep their original returnedAt
            UUID loanId = UUID.randomUUID();
            Loan loan = loan(loanId, LoanType.OUTGOING);
            LocalDate earlierReturn = LocalDate.now().minusDays(5);
            LoanItem alreadyReturned = loanItem(loan, UUID.randomUUID(), earlierReturn);
            LoanItem stillOpen = loanItem(loan, UUID.randomUUID(), null);
            when(loanRepository.findByIdAndOrganizationId(loanId, TENANT)).thenReturn(Optional.of(loan));
            when(loanItemRepository.findByLoanId(loanId)).thenReturn(List.of(alreadyReturned, stillOpen));
            when(loanRepository.save(loan)).thenReturn(loan);

            LocalDate today = LocalDate.now();
            service.returnLoan(loanId, new ReturnLoanRequest(today));

            assertThat(alreadyReturned.getReturnedAt()).isEqualTo(earlierReturn);
            assertThat(stillOpen.getReturnedAt()).isEqualTo(today);
        }

        @Test
        void throwsLoanAlreadyClosed_whenLoanReturned() {
            UUID loanId = UUID.randomUUID();
            Loan loan = loan(loanId, LoanType.OUTGOING);
            loan.setReturnedAt(LocalDate.now().minusDays(1));
            when(loanRepository.findByIdAndOrganizationId(loanId, TENANT)).thenReturn(Optional.of(loan));

            assertThatThrownBy(() -> service.returnLoan(loanId, new ReturnLoanRequest(null)))
                    .isInstanceOf(LoanAlreadyClosedException.class);
            verify(loanRepository, never()).save(any());
        }

        @Test
        void throwsLoanNotFound_whenWrongTenant() {
            UUID loanId = UUID.randomUUID();
            when(loanRepository.findByIdAndOrganizationId(loanId, TENANT)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.returnLoan(loanId, new ReturnLoanRequest(null)))
                    .isInstanceOf(LoanNotFoundException.class);
        }
    }

    // ── ReturnLoanItem ────────────────────────────────────────────────────────

    @Nested
    @DisplayName("returnLoanItem")
    class ReturnLoanItem {

        @Test
        void setsItemReturnedAt_andLeavesLoanOpen_whenOtherItemsUnreturned() {
            UUID loanId = UUID.randomUUID();
            Loan loan = loan(loanId, LoanType.OUTGOING);
            LoanItem target = loanItem(loan, UUID.randomUUID(), null);
            LoanItem other = loanItem(loan, UUID.randomUUID(), null);
            when(loanRepository.findByIdAndOrganizationId(loanId, TENANT)).thenReturn(Optional.of(loan));
            when(loanItemRepository.findByIdAndLoanId(target.getId(), loanId)).thenReturn(Optional.of(target));
            when(loanItemRepository.findByLoanId(loanId)).thenReturn(List.of(target, other));

            service.returnLoanItem(loanId, target.getId(), new ReturnLoanRequest(null));

            assertThat(target.getReturnedAt()).isEqualTo(LocalDate.now());
            assertThat(loan.getReturnedAt()).isNull();
            // Loan must NOT be saved when not auto-closed
            verify(loanRepository, never()).save(any());
        }

        @Test
        void autoClosesLoan_whenAllItemsReturnedAfterThisOne() {
            UUID loanId = UUID.randomUUID();
            Loan loan = loan(loanId, LoanType.OUTGOING);
            LocalDate prevReturn = LocalDate.now().minusDays(3);
            LoanItem alreadyReturned = loanItem(loan, UUID.randomUUID(), prevReturn);
            LoanItem lastOne = loanItem(loan, UUID.randomUUID(), null);
            when(loanRepository.findByIdAndOrganizationId(loanId, TENANT)).thenReturn(Optional.of(loan));
            when(loanItemRepository.findByIdAndLoanId(lastOne.getId(), loanId)).thenReturn(Optional.of(lastOne));
            when(loanItemRepository.findByLoanId(loanId)).thenReturn(List.of(alreadyReturned, lastOne));

            LocalDate today = LocalDate.now();
            service.returnLoanItem(loanId, lastOne.getId(), new ReturnLoanRequest(today));

            assertThat(lastOne.getReturnedAt()).isEqualTo(today);
            assertThat(loan.getReturnedAt()).isEqualTo(today);
            verify(loanRepository).save(loan);
        }

        @Test
        void usesProvidedReturnDate_forItemAndAutoClose() {
            UUID loanId = UUID.randomUUID();
            Loan loan = loan(loanId, LoanType.OUTGOING);
            LoanItem only = loanItem(loan, UUID.randomUUID(), null);
            when(loanRepository.findByIdAndOrganizationId(loanId, TENANT)).thenReturn(Optional.of(loan));
            when(loanItemRepository.findByIdAndLoanId(only.getId(), loanId)).thenReturn(Optional.of(only));
            when(loanItemRepository.findByLoanId(loanId)).thenReturn(List.of(only));

            LocalDate explicit = LocalDate.now().minusDays(1);
            service.returnLoanItem(loanId, only.getId(), new ReturnLoanRequest(explicit));

            assertThat(only.getReturnedAt()).isEqualTo(explicit);
            assertThat(loan.getReturnedAt()).isEqualTo(explicit);
        }

        @Test
        void throwsLoanItemNotFound_whenItemBelongsToDifferentLoan() {
            UUID loanId = UUID.randomUUID();
            UUID liId = UUID.randomUUID();
            Loan loan = loan(loanId, LoanType.OUTGOING);
            when(loanRepository.findByIdAndOrganizationId(loanId, TENANT)).thenReturn(Optional.of(loan));
            when(loanItemRepository.findByIdAndLoanId(liId, loanId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.returnLoanItem(loanId, liId, new ReturnLoanRequest(null)))
                    .isInstanceOf(LoanItemNotFoundException.class);
        }

        @Test
        void throwsLoanAlreadyClosed_whenLoanReturned() {
            UUID loanId = UUID.randomUUID();
            Loan loan = loan(loanId, LoanType.OUTGOING);
            loan.setReturnedAt(LocalDate.now().minusDays(1));
            when(loanRepository.findByIdAndOrganizationId(loanId, TENANT)).thenReturn(Optional.of(loan));

            assertThatThrownBy(() -> service.returnLoanItem(loanId, UUID.randomUUID(),
                    new ReturnLoanRequest(null)))
                    .isInstanceOf(LoanAlreadyClosedException.class);
        }

        @Test
        void throwsLoanNotFound_whenWrongTenant() {
            UUID loanId = UUID.randomUUID();
            when(loanRepository.findByIdAndOrganizationId(loanId, TENANT)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.returnLoanItem(loanId, UUID.randomUUID(),
                    new ReturnLoanRequest(null)))
                    .isInstanceOf(LoanNotFoundException.class);
        }
    }
}
