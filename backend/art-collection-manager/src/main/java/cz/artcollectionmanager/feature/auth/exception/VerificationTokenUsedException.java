package cz.artcollectionmanager.feature.auth.exception;

import cz.artcollectionmanager.common.exception.AppException;
import org.springframework.http.HttpStatus;

public class VerificationTokenUsedException extends AppException {

    @Override
    public String getCode() {
        return "AUTH_TOKEN_USED";
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.BAD_REQUEST;
    }
}
