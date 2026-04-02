package cz.artcollectionmanager.feature.creator.exception;

import cz.artcollectionmanager.common.exception.AppException;
import org.springframework.http.HttpStatus;

public class CreatorNotFoundException extends AppException {

    @Override
    public String getCode() {
        return "CREATOR_NOT_FOUND";
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.NOT_FOUND;
    }
}
