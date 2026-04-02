package cz.artcollectionmanager.feature.document.exception;

import cz.artcollectionmanager.common.exception.AppException;
import org.springframework.http.HttpStatus;

public class DocumentTooLargeException extends AppException {

    @Override
    public String getCode() {
        return "DOCUMENT_TOO_LARGE";
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.BAD_REQUEST;
    }
}
