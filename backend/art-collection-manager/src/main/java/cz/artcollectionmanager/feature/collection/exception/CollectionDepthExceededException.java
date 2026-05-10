package cz.artcollectionmanager.feature.collection.exception;

import cz.artcollectionmanager.common.exception.AppException;
import org.springframework.http.HttpStatus;

public class CollectionDepthExceededException extends AppException {

    @Override
    public String getCode() {
        return "COLLECTION_MAX_DEPTH_EXCEEDED";
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.UNPROCESSABLE_CONTENT;
    }
}
