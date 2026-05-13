package cz.artcollectionmanager.feature.item.exception;

import cz.artcollectionmanager.common.exception.AppException;
import org.springframework.http.HttpStatus;

public class PhotoTooLargeException extends AppException {

    @Override
    public String getCode() {
        return "PHOTO_TOO_LARGE";
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.BAD_REQUEST;
    }
}
