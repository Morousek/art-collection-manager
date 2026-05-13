package cz.artcollectionmanager.feature.account.exception;

import cz.artcollectionmanager.common.exception.AppException;
import org.springframework.http.HttpStatus;

public class AlreadyMemberException extends AppException {

    @Override
    public String getCode() {
        return "MEMBER_ALREADY_EXISTS";
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.CONFLICT;
    }
}
