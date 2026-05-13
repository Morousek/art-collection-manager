package cz.artcollectionmanager.feature.account.exception;

import cz.artcollectionmanager.common.exception.AppException;
import org.springframework.http.HttpStatus;

public class InvitationNotFoundException extends AppException {

    @Override
    public String getCode() {
        return "INVITATION_NOT_FOUND";
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.NOT_FOUND;
    }
}
