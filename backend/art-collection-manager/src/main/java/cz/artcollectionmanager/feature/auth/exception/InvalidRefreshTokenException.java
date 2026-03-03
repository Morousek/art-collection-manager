package cz.artcollectionmanager.feature.auth.exception;

import cz.artcollectionmanager.common.exception.AppException;
import org.springframework.http.HttpStatus;

public class InvalidRefreshTokenException extends AppException {

    @Override
    public String getCode() {
        return "AUTH_TOKEN_INVALID";
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.UNAUTHORIZED;
    }
}
