package cz.artcollectionmanager.feature.account.exception;

import cz.artcollectionmanager.common.exception.AppException;
import org.springframework.http.HttpStatus;

public class CannotRemoveSelfException extends AppException {

    @Override
    public String getCode() {
        return "MEMBER_CANNOT_REMOVE_SELF";
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.BAD_REQUEST;
    }
}
