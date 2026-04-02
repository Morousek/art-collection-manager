package cz.artcollectionmanager.feature.document.exception;

import cz.artcollectionmanager.common.exception.AppException;
import org.springframework.http.HttpStatus;

public class ItemDocumentNotFoundException extends AppException {

    @Override
    public String getCode() {
        return "ITEM_DOCUMENT_NOT_FOUND";
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.NOT_FOUND;
    }
}
