package cz.artcollectionmanager.feature.collection.exception;

import cz.artcollectionmanager.common.exception.AppException;
import org.springframework.http.HttpStatus;

public class CollectionNotEmptyException extends AppException {

    @Override
    public String getCode() {
        return "COLLECTION_NOT_EMPTY";
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.UNPROCESSABLE_CONTENT;
    }
}
