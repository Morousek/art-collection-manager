package cz.artcollectionmanager.feature.loan.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record CreateLoanItemRequest(
        @NotNull UUID itemId,
        String notes
) {}
