package cz.artcollectionmanager.feature.collection.exception;

import cz.artcollectionmanager.common.exception.AppException;
import org.springframework.http.HttpStatus;

public class SystemAttributeCannotBeUpdatedException extends AppException {

    @Override
    public String getCode() {
        return "SYSTEM_ATTRIBUTE_CANNOT_BE_UPDATED";
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.FORBIDDEN;
    }
}
