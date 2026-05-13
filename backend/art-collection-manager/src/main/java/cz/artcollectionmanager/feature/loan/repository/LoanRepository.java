package cz.artcollectionmanager.feature.loan.repository;

import cz.artcollectionmanager.feature.loan.model.Loan;
import cz.artcollectionmanager.feature.loan.model.LoanType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LoanRepository extends JpaRepository<Loan, UUID> {

    Optional<Loan> findByIdAndOrganizationId(UUID id, UUID organizationId);

    boolean existsByCounterpartyId(UUID counterpartyId);

    @Query("""
            SELECT l FROM Loan l
            JOIN FETCH l.counterparty
            WHERE l.organizationId = :orgId
              AND (:loanType IS NULL OR l.loanType = :loanType)
              AND (
                :status IS NULL
                OR (:status = 'RETURNED' AND l.returnedAt IS NOT NULL)
                OR (:status = 'ACTIVE'   AND l.returnedAt IS NULL AND (l.expectedReturnAt IS NULL OR l.expectedReturnAt >= :today))
                OR (:status = 'OVERDUE'  AND l.returnedAt IS NULL AND l.expectedReturnAt < :today)
              )
            ORDER BY l.loanedAt DESC
            """)
    Page<Loan> findAll(
            @Param("orgId") UUID orgId,
            @Param("loanType") LoanType loanType,
            @Param("status") String status,
            @Param("today") LocalDate today,
            Pageable pageable
    );

    @Query("""
            SELECT l FROM Loan l
            JOIN FETCH l.counterparty
            WHERE l.counterparty.id = :counterpartyId
              AND l.organizationId = :orgId
            ORDER BY l.loanedAt DESC
            """)
    List<Loan> findByCounterpartyId(@Param("counterpartyId") UUID counterpartyId, @Param("orgId") UUID orgId);
}
