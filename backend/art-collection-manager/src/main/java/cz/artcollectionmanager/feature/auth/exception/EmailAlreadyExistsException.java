package cz.artcollectionmanager.feature.auth.exception;

import cz.artcollectionmanager.common.exception.AppException;
import org.springframework.http.HttpStatus;

public class EmailAlreadyExistsException extends AppException {

    @Override
    public String getCode() {
        return "AUTH_EMAIL_EXISTS";
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.CONFLICT;
    }
}
