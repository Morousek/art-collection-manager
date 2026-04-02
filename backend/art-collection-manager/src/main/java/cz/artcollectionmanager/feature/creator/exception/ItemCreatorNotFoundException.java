package cz.artcollectionmanager.feature.creator.exception;

import cz.artcollectionmanager.common.exception.AppException;
import org.springframework.http.HttpStatus;

public class ItemCreatorNotFoundException extends AppException {

    @Override
    public String getCode() {
        return "ITEM_CREATOR_NOT_FOUND";
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.NOT_FOUND;
    }
}
