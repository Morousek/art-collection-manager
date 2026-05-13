package cz.artcollectionmanager.feature.collection.exception;

import cz.artcollectionmanager.common.exception.AppException;
import org.springframework.http.HttpStatus;

public class DuplicateAttributeKeyException extends AppException {

    @Override
    public String getCode() {
        return "COLLECTION_ATTRIBUTE_KEY_EXISTS";
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.CONFLICT;
    }
}
