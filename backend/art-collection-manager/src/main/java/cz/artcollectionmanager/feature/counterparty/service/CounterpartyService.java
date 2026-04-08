package cz.artcollectionmanager.feature.counterparty.service;

import cz.artcollectionmanager.common.tenant.TenantContext;
import cz.artcollectionmanager.feature.counterparty.dto.*;
import cz.artcollectionmanager.feature.counterparty.exception.CounterpartyHasLoansException;
import cz.artcollectionmanager.feature.counterparty.exception.CounterpartyNotFoundException;
import cz.artcollectionmanager.feature.counterparty.mapper.CounterpartyMapper;
import cz.artcollectionmanager.feature.counterparty.model.Counterparty;
import cz.artcollectionmanager.feature.counterparty.repository.CounterpartyRepository;
import cz.artcollectionmanager.feature.loan.repository.LoanRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Manages counterparties (persons or organizations involved in loans).
 * All operations are scoped to the current tenant via {@link TenantContext}.
 */
@Service
@RequiredArgsConstructor
public class CounterpartyService {

    private final CounterpartyRepository counterpartyRepository;
    private final LoanRepository loanRepository;
    private final CounterpartyMapper counterpartyMapper;

    // ── Queries ───────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public CounterpartyResponse getById(UUID id) {
        return counterpartyMapper.toResponse(findCounterparty(id));
    }

    @Transactional(readOnly = true)
    public List<CounterpartySummaryResponse> suggest(String query) {
        if (query == null || query.isBlank()) return List.of();
        UUID orgId = TenantContext.get();
        return counterpartyRepository.suggest(orgId, query.strip()).stream()
                .map(counterpartyMapper::toSummaryResponse)
                .toList();
    }

    // ── Commands ──────────────────────────────────────────────────────────────

    @Transactional
    public CounterpartyResponse create(CreateCounterpartyRequest request) {
        Counterparty counterparty = Counterparty.builder()
                .organizationId(TenantContext.get())
                .name(request.name().strip())
                .type(request.type())
                .email(request.email())
                .phone(request.phone())
                .note(request.note())
                .build();
        return counterpartyMapper.toResponse(counterpartyRepository.save(counterparty));
    }

    @Transactional
    public CounterpartyResponse update(UUID id, UpdateCounterpartyRequest request) {
        Counterparty counterparty = findCounterparty(id);
        counterparty.setName(request.name().strip());
        counterparty.setType(request.type());
        counterparty.setEmail(request.email());
        counterparty.setPhone(request.phone());
        counterparty.setNote(request.note());
        return counterpartyMapper.toResponse(counterpartyRepository.save(counterparty));
    }

    @Transactional
    public void delete(UUID id) {
        Counterparty counterparty = findCounterparty(id);
        if (loanRepository.existsByCounterpartyId(counterparty.getId())) {
            throw new CounterpartyHasLoansException();
        }
        counterpartyRepository.delete(counterparty);
    }

    // ── Private ───────────────────────────────────────────────────────────────

    private Counterparty findCounterparty(UUID id) {
        return counterpartyRepository.findByIdAndOrganizationId(id, TenantContext.get())
                .orElseThrow(CounterpartyNotFoundException::new);
    }
}
