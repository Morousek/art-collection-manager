package cz.artcollectionmanager.feature.loan.dto;

import java.time.LocalDate;

public record ReturnLoanRequest(
        LocalDate returnedAt
) {}
