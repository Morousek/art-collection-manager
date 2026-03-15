package cz.artcollectionmanager.feature.collection.exception;

import cz.artcollectionmanager.common.exception.AppException;
import org.springframework.http.HttpStatus;

public class SystemAttributeCannotBeDeletedException extends AppException {

    @Override
    public String getCode() {
        return "SYSTEM_ATTRIBUTE_CANNOT_BE_DELETED";
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.FORBIDDEN;
    }
}
