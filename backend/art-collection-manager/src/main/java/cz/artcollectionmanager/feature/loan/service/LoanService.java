package cz.artcollectionmanager.feature.loan.service;

import cz.artcollectionmanager.common.dto.PageResponse;
import cz.artcollectionmanager.common.tenant.TenantContext;
import cz.artcollectionmanager.feature.counterparty.exception.CounterpartyNotFoundException;
import cz.artcollectionmanager.feature.counterparty.model.Counterparty;
import cz.artcollectionmanager.feature.counterparty.repository.CounterpartyRepository;
import cz.artcollectionmanager.feature.item.exception.ItemNotFoundException;
import cz.artcollectionmanager.feature.item.model.Item;
import cz.artcollectionmanager.feature.item.repository.ItemRepository;
import cz.artcollectionmanager.feature.loan.dto.*;
import cz.artcollectionmanager.feature.loan.exception.*;
import cz.artcollectionmanager.feature.loan.mapper.LoanMapper;
import cz.artcollectionmanager.feature.loan.model.Loan;
import cz.artcollectionmanager.feature.loan.model.LoanItem;
import cz.artcollectionmanager.feature.loan.model.LoanType;
import cz.artcollectionmanager.feature.loan.repository.LoanItemRepository;
import cz.artcollectionmanager.feature.loan.repository.LoanRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Manages loans and their items.
 * All operations are scoped to the current tenant via {@link TenantContext}.
 */
@Service
@RequiredArgsConstructor
public class LoanService {

    private final LoanRepository loanRepository;
    private final LoanItemRepository loanItemRepository;
    private final CounterpartyRepository counterpartyRepository;
    private final ItemRepository itemRepository;
    private final LoanMapper loanMapper;


    @Transactional(readOnly = true)
    public PageResponse<LoanListItemResponse> getAll(LoanType loanType, String status, Pageable pageable) {
        UUID orgId = TenantContext.get();
        Page<Loan> page = loanRepository.findAll(orgId, loanType, status, LocalDate.now(), pageable);

        List<UUID> loanIds = page.getContent().stream().map(Loan::getId).toList();
        Map<UUID, Long> itemCounts = loanIds.isEmpty() ? Map.of() :
                loanItemRepository.countByLoanIds(loanIds).stream()
                        .collect(Collectors.toMap(row -> (UUID) row[0], row -> (Long) row[1]));

        return PageResponse.of(page.map(loan ->
                loanMapper.toListItemResponse(loan, itemCounts.getOrDefault(loan.getId(), 0L).intValue())));
    }

    @Transactional(readOnly = true)
    public LoanResponse getById(UUID id) {
        Loan loan = findLoan(id);
        List<LoanItem> items = loanItemRepository.findByLoanId(id);
        return loanMapper.toResponse(loan, items);
    }

    @Transactional(readOnly = true)
    public List<ItemLoanSummaryResponse> getByItem(UUID itemId) {
        UUID orgId = TenantContext.get();
        return loanItemRepository.findByItemIdWithLoan(itemId, orgId).stream()
                .map(loanMapper::toItemLoanSummaryResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<LoanListItemResponse> getByCounterparty(UUID counterpartyId) {
        UUID orgId = TenantContext.get();
        List<Loan> loans = loanRepository.findByCounterpartyId(counterpartyId, orgId);

        List<UUID> loanIds = loans.stream().map(Loan::getId).toList();
        Map<UUID, Long> itemCounts = loanIds.isEmpty() ? Map.of() :
                loanItemRepository.countByLoanIds(loanIds).stream()
                        .collect(Collectors.toMap(row -> (UUID) row[0], row -> (Long) row[1]));

        return loans.stream()
                .map(loan -> loanMapper.toListItemResponse(loan, itemCounts.getOrDefault(loan.getId(), 0L).intValue()))
                .toList();
    }


    @Transactional
    public LoanResponse create(CreateLoanRequest request) {
        UUID orgId = TenantContext.get();

        Counterparty counterparty = counterpartyRepository
                .findByIdAndOrganizationId(request.counterpartyId(), orgId)
                .orElseThrow(CounterpartyNotFoundException::new);

        Loan loan = Loan.builder()
                .organizationId(orgId)
                .counterparty(counterparty)
                .loanType(request.loanType())
                .loanedAt(request.loanedAt())
                .expectedReturnAt(request.expectedReturnAt())
                .purpose(request.purpose())
                .notes(request.notes())
                .build();

        List<LoanItem> loanItems = request.items().stream()
                .map(req -> buildLoanItem(loan, req, request.loanType()))
                .toList();

        loan.getItems().addAll(loanItems);
        Loan saved = loanRepository.save(loan);
        return loanMapper.toResponse(saved, saved.getItems());
    }

    @Transactional
    public LoanResponse update(UUID id, UpdateLoanRequest request) {
        Loan loan = findLoan(id);
        loan.setExpectedReturnAt(request.expectedReturnAt());
        loan.setPurpose(request.purpose());
        loan.setNotes(request.notes());
        Loan saved = loanRepository.save(loan);
        List<LoanItem> items = loanItemRepository.findByLoanId(saved.getId());
        return loanMapper.toResponse(saved, items);
    }

    @Transactional
    public LoanResponse returnLoan(UUID id, ReturnLoanRequest request) {
        Loan loan = findLoan(id);
        if (loan.getReturnedAt() != null) throw new LoanAlreadyClosedException();

        LocalDate returnDate = request.returnedAt() != null ? request.returnedAt() : LocalDate.now();
        loan.setReturnedAt(returnDate);

        List<LoanItem> items = loanItemRepository.findByLoanId(id);
        items.stream()
                .filter(li -> li.getReturnedAt() == null)
                .forEach(li -> li.setReturnedAt(returnDate));
        loanItemRepository.saveAll(items);

        Loan saved = loanRepository.save(loan);
        return loanMapper.toResponse(saved, items);
    }

    @Transactional
    public LoanResponse returnLoanItem(UUID loanId, UUID loanItemId, ReturnLoanRequest request) {
        Loan loan = findLoan(loanId);
        if (loan.getReturnedAt() != null) throw new LoanAlreadyClosedException();

        LoanItem loanItem = loanItemRepository.findByIdAndLoanId(loanItemId, loanId)
                .orElseThrow(LoanItemNotFoundException::new);

        LocalDate returnDate = request.returnedAt() != null ? request.returnedAt() : LocalDate.now();
        loanItem.setReturnedAt(returnDate);
        loanItemRepository.save(loanItem);

        List<LoanItem> items = loanItemRepository.findByLoanId(loanId);

        // Auto-close the loan when all items are returned
        boolean allReturned = items.stream().allMatch(li -> li.getReturnedAt() != null);
        if (allReturned) {
            loan.setReturnedAt(returnDate);
            loanRepository.save(loan);
        }

        return loanMapper.toResponse(loan, items);
    }


    private Loan findLoan(UUID id) {
        return loanRepository.findByIdAndOrganizationId(id, TenantContext.get())
                .orElseThrow(LoanNotFoundException::new);
    }

    private LoanItem buildLoanItem(Loan loan, CreateLoanItemRequest req, LoanType loanType) {
        UUID orgId = TenantContext.get();
        Item item = itemRepository.findByIdAndOrganizationId(req.itemId(), orgId)
                .orElseThrow(ItemNotFoundException::new);

        // OUTGOING: an item cannot be lent out twice simultaneously.
        // INCOMING: an item on any active loan cannot be registered as incoming
        //           (it is not available — it is either out or already recorded as incoming).
        if (loanType == LoanType.OUTGOING && loanItemRepository.existsActiveLoanOfType(item.getId(), LoanType.OUTGOING)) {
            throw new ItemAlreadyOnLoanException();
        }
        if (loanType == LoanType.INCOMING && loanItemRepository.existsAnyActiveLoan(item.getId())) {
            throw new ItemNotAvailableException();
        }

        return LoanItem.builder()
                .loan(loan)
                .item(item)
                .notes(req.notes())
                .build();
    }
}
