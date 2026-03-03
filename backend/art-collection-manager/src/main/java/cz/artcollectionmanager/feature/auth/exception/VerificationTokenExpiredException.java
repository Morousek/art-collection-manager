package cz.artcollectionmanager.feature.auth.exception;

import cz.artcollectionmanager.common.exception.AppException;
import org.springframework.http.HttpStatus;

public class VerificationTokenExpiredException extends AppException {

    @Override
    public String getCode() {
        return "AUTH_TOKEN_EXPIRED";
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.BAD_REQUEST;
    }
}
