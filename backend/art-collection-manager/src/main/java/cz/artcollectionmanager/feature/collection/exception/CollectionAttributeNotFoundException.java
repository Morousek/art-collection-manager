package cz.artcollectionmanager.feature.collection.exception;

import cz.artcollectionmanager.common.exception.AppException;
import org.springframework.http.HttpStatus;

public class CollectionAttributeNotFoundException extends AppException {

    @Override
    public String getCode() {
        return "COLLECTION_ATTRIBUTE_NOT_FOUND";
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.NOT_FOUND;
    }
}
