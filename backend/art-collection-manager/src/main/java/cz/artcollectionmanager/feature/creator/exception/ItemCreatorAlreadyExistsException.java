package cz.artcollectionmanager.feature.creator.exception;

import cz.artcollectionmanager.common.exception.AppException;
import org.springframework.http.HttpStatus;

public class ItemCreatorAlreadyExistsException extends AppException {

    @Override
    public String getCode() {
        return "ITEM_CREATOR_ALREADY_EXISTS";
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.CONFLICT;
    }
}
