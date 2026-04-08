package cz.artcollectionmanager.feature.loan.dto;

import java.time.LocalDate;

public record UpdateLoanRequest(
        LocalDate expectedReturnAt,
        String purpose,
        String notes
) {}
