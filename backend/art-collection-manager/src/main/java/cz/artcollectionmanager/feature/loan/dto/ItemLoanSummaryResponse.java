package cz.artcollectionmanager.feature.loan.dto;

import cz.artcollectionmanager.feature.counterparty.dto.CounterpartySummaryResponse;
import cz.artcollectionmanager.feature.loan.model.LoanStatus;
import cz.artcollectionmanager.feature.loan.model.LoanType;

import java.time.LocalDate;
import java.util.UUID;

public record ItemLoanSummaryResponse(
        UUID id,
        LoanType loanType,
        LoanStatus status,
        CounterpartySummaryResponse counterparty,
        LocalDate loanedAt,
        LocalDate expectedReturnAt,
        LocalDate itemReturnedAt
) {}
