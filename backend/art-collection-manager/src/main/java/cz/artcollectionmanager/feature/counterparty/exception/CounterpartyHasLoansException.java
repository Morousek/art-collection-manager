package cz.artcollectionmanager.feature.counterparty.exception;

import cz.artcollectionmanager.common.exception.AppException;
import org.springframework.http.HttpStatus;

public class CounterpartyHasLoansException extends AppException {

    @Override
    public String getCode() {
        return "COUNTERPARTY_HAS_LOANS";
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.CONFLICT;
    }
}
