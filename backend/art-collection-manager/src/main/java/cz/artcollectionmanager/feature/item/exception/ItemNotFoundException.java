package cz.artcollectionmanager.feature.item.exception;

import cz.artcollectionmanager.common.exception.AppException;
import org.springframework.http.HttpStatus;

public class ItemNotFoundException extends AppException {

    @Override
    public String getCode() {
        return "ITEM_NOT_FOUND";
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.NOT_FOUND;
    }
}
