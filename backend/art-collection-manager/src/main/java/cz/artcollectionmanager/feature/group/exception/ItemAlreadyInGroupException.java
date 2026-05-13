package cz.artcollectionmanager.feature.group.exception;

import cz.artcollectionmanager.common.exception.AppException;
import org.springframework.http.HttpStatus;

public class ItemAlreadyInGroupException extends AppException {

    @Override
    public String getCode() {
        return "ITEM_ALREADY_IN_GROUP";
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.CONFLICT;
    }
}
