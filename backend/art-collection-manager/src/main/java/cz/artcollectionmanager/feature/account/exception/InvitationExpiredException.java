package cz.artcollectionmanager.feature.account.exception;

import cz.artcollectionmanager.common.exception.AppException;
import org.springframework.http.HttpStatus;

public class InvitationExpiredException extends AppException {

    @Override
    public String getCode() {
        return "INVITATION_EXPIRED";
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.BAD_REQUEST;
    }
}
