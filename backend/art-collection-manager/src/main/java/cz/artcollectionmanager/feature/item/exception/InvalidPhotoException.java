package cz.artcollectionmanager.feature.item.exception;

import cz.artcollectionmanager.common.exception.AppException;
import org.springframework.http.HttpStatus;

public class InvalidPhotoException extends AppException {

    @Override
    public String getCode() {
        return "INVALID_PHOTO";
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.BAD_REQUEST;
    }
}
