package cz.artcollectionmanager.feature.loan.dto;

import java.time.LocalDate;
import java.util.UUID;

public record LoanItemResponse(
        UUID id,
        UUID itemId,
        String itemName,
        String collectionName,
        LocalDate returnedAt,
        String notes
) {}
