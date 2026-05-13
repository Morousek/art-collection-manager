package cz.artcollectionmanager.feature.loan.exception;

import cz.artcollectionmanager.common.exception.AppException;
import org.springframework.http.HttpStatus;

public class ItemAlreadyOnLoanException extends AppException {

    @Override
    public String getCode() {
        return "ITEM_ALREADY_ON_LOAN";
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.CONFLICT;
    }
}
