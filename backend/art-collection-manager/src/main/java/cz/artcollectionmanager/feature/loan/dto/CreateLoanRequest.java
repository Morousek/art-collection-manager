package cz.artcollectionmanager.feature.loan.dto;

import cz.artcollectionmanager.feature.loan.model.LoanType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record CreateLoanRequest(
        @NotNull UUID counterpartyId,
        @NotNull LoanType loanType,
        @NotNull LocalDate loanedAt,
        LocalDate expectedReturnAt,
        String purpose,
        String notes,
        @NotEmpty @Valid List<CreateLoanItemRequest> items
) {}
