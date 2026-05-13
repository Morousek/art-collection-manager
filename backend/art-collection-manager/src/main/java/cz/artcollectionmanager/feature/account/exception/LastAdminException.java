package cz.artcollectionmanager.feature.account.exception;

import cz.artcollectionmanager.common.exception.AppException;
import org.springframework.http.HttpStatus;

public class LastAdminException extends AppException {

    @Override
    public String getCode() {
        return "MEMBER_LAST_ADMIN";
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.CONFLICT;
    }
}
