package cz.artcollectionmanager.feature.document.exception;

import cz.artcollectionmanager.common.exception.AppException;
import org.springframework.http.HttpStatus;

public class UnsupportedDocumentTypeException extends AppException {

    @Override
    public String getCode() {
        return "UNSUPPORTED_DOCUMENT_TYPE";
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.BAD_REQUEST;
    }
}
