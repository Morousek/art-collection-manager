package cz.artcollectionmanager.feature.loan.exception;

import cz.artcollectionmanager.common.exception.AppException;
import org.springframework.http.HttpStatus;

public class ItemNotAvailableException extends AppException {

    @Override
    public String getCode() {
        return "ITEM_NOT_AVAILABLE";
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.CONFLICT;
    }
}
