package cz.artcollectionmanager.feature.loan.mapper;

import cz.artcollectionmanager.feature.counterparty.mapper.CounterpartyMapper;
import cz.artcollectionmanager.feature.loan.dto.ItemLoanSummaryResponse;
import cz.artcollectionmanager.feature.loan.dto.LoanItemResponse;
import cz.artcollectionmanager.feature.loan.dto.LoanListItemResponse;
import cz.artcollectionmanager.feature.loan.dto.LoanResponse;
import cz.artcollectionmanager.feature.loan.model.Loan;
import cz.artcollectionmanager.feature.loan.model.LoanItem;
import cz.artcollectionmanager.feature.loan.model.LoanStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

@Component
@RequiredArgsConstructor
public class LoanMapper {

    private final CounterpartyMapper counterpartyMapper;

    public LoanStatus computeStatus(Loan loan) {
        if (loan.getReturnedAt() != null) return LoanStatus.RETURNED;
        LocalDate today = LocalDate.now();
        if (loan.getExpectedReturnAt() != null && loan.getExpectedReturnAt().isBefore(today)) {
            return LoanStatus.OVERDUE;
        }
        return LoanStatus.ACTIVE;
    }

    public LoanResponse toResponse(Loan loan, List<LoanItem> items) {
        return new LoanResponse(
                loan.getId(),
                loan.getLoanType(),
                computeStatus(loan),
                counterpartyMapper.toResponse(loan.getCounterparty()),
                loan.getLoanedAt(),
                loan.getExpectedReturnAt(),
                loan.getReturnedAt(),
                loan.getPurpose(),
                loan.getNotes(),
                items.stream().map(this::toLoanItemResponse).toList(),
                loan.getCreatedAt(),
                loan.getUpdatedAt()
        );
    }

    public LoanListItemResponse toListItemResponse(Loan loan, int itemCount) {
        return new LoanListItemResponse(
                loan.getId(),
                loan.getLoanType(),
                computeStatus(loan),
                counterpartyMapper.toSummaryResponse(loan.getCounterparty()),
                loan.getLoanedAt(),
                loan.getExpectedReturnAt(),
                itemCount
        );
    }

    public ItemLoanSummaryResponse toItemLoanSummaryResponse(LoanItem loanItem) {
        Loan loan = loanItem.getLoan();
        return new ItemLoanSummaryResponse(
                loan.getId(),
                loan.getLoanType(),
                computeStatus(loan),
                counterpartyMapper.toSummaryResponse(loan.getCounterparty()),
                loan.getLoanedAt(),
                loan.getExpectedReturnAt(),
                loanItem.getReturnedAt()
        );
    }

    public LoanItemResponse toLoanItemResponse(LoanItem loanItem) {
        return new LoanItemResponse(
                loanItem.getId(),
                loanItem.getItem().getId(),
                loanItem.getItem().getName(),
                loanItem.getItem().getCollection().getName(),
                loanItem.getReturnedAt(),
                loanItem.getNotes()
        );
    }
}
