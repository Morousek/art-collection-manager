package cz.artcollectionmanager.feature.loan.exception;

import cz.artcollectionmanager.common.exception.AppException;
import org.springframework.http.HttpStatus;

public class LoanAlreadyClosedException extends AppException {

    @Override
    public String getCode() {
        return "LOAN_ALREADY_CLOSED";
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.CONFLICT;
    }
}
