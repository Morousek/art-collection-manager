package cz.artcollectionmanager.feature.loan.repository;

import cz.artcollectionmanager.feature.loan.model.LoanItem;
import cz.artcollectionmanager.feature.loan.model.LoanType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LoanItemRepository extends JpaRepository<LoanItem, UUID> {

    Optional<LoanItem> findByIdAndLoanId(UUID id, UUID loanId);

    List<LoanItem> findByLoanId(UUID loanId);

    @Query("""
            SELECT li FROM LoanItem li
            JOIN FETCH li.loan l
            JOIN FETCH l.counterparty
            WHERE li.item.id = :itemId
              AND l.organizationId = :orgId
            ORDER BY l.loanedAt DESC
            """)
    List<LoanItem> findByItemIdWithLoan(@Param("itemId") UUID itemId, @Param("orgId") UUID orgId);

    @Query("""
            SELECT li.loan.id, COUNT(li)
            FROM LoanItem li
            WHERE li.loan.id IN :loanIds
            GROUP BY li.loan.id
            """)
    List<Object[]> countByLoanIds(@Param("loanIds") List<UUID> loanIds);

    /**
     * Returns true if the item has any active loan (OUTGOING or INCOMING).
     * Used to block INCOMING: item on any active loan cannot be received again.
     */
    @Query("""
            SELECT COUNT(li) > 0 FROM LoanItem li
            WHERE li.item.id = :itemId
              AND li.returnedAt IS NULL
              AND li.loan.returnedAt IS NULL
            """)
    boolean existsAnyActiveLoan(@Param("itemId") UUID itemId);

    /**
     * Returns true if the item has an active loan of the given type.
     * Used to block OUTGOING: item already on active OUTGOING cannot be lent again.
     */
    @Query("""
            SELECT COUNT(li) > 0 FROM LoanItem li
            WHERE li.item.id = :itemId
              AND li.returnedAt IS NULL
              AND li.loan.loanType = :loanType
              AND li.loan.returnedAt IS NULL
            """)
    boolean existsActiveLoanOfType(@Param("itemId") UUID itemId, @Param("loanType") LoanType loanType);

    List<LoanItem> findByItemId(UUID itemId);
}
