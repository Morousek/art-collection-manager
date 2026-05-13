package cz.artcollectionmanager.feature.loan.model;

/**
 * Derived loan status — never stored in the database.
 * Computed from {@code returnedAt} and {@code expectedReturnAt} relative to today.
 */
public enum LoanStatus {
    ACTIVE,
    OVERDUE,
    RETURNED
}
