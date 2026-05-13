package cz.artcollectionmanager.feature.auth.exception;

import cz.artcollectionmanager.common.exception.AppException;
import org.springframework.http.HttpStatus;

public class EmailNotVerifiedException extends AppException {

    @Override
    public String getCode() {
        return "AUTH_EMAIL_NOT_VERIFIED";
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.UNAUTHORIZED;
    }
}
