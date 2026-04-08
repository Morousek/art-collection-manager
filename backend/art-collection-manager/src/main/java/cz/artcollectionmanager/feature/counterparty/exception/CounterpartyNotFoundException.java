package cz.artcollectionmanager.feature.counterparty.exception;

import cz.artcollectionmanager.common.exception.AppException;
import org.springframework.http.HttpStatus;

public class CounterpartyNotFoundException extends AppException {

    @Override
    public String getCode() {
        return "COUNTERPARTY_NOT_FOUND";
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.NOT_FOUND;
    }
}
