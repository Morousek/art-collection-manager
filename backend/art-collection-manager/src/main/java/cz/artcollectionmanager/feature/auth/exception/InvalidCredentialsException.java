package cz.artcollectionmanager.feature.auth.exception;

import cz.artcollectionmanager.common.exception.AppException;
import org.springframework.http.HttpStatus;

public class InvalidCredentialsException extends AppException {

    @Override
    public String getCode() {
        return "AUTH_CREDENTIALS_INVALID";
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.UNAUTHORIZED;
    }
}
