package cz.artcollectionmanager.feature.loan.dto;

import cz.artcollectionmanager.feature.counterparty.dto.CounterpartyResponse;
import cz.artcollectionmanager.feature.loan.model.LoanStatus;
import cz.artcollectionmanager.feature.loan.model.LoanType;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record LoanResponse(
        UUID id,
        LoanType loanType,
        LoanStatus status,
        CounterpartyResponse counterparty,
        LocalDate loanedAt,
        LocalDate expectedReturnAt,
        LocalDate returnedAt,
        String purpose,
        String notes,
        List<LoanItemResponse> items,
        Instant createdAt,
        Instant updatedAt
) {}
