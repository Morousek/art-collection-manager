package cz.artcollectionmanager.feature.item.exception;

import cz.artcollectionmanager.common.exception.AppException;
import org.springframework.http.HttpStatus;

public class UnsupportedPhotoTypeException extends AppException {

    @Override
    public String getCode() {
        return "UNSUPPORTED_PHOTO_TYPE";
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.BAD_REQUEST;
    }
}
