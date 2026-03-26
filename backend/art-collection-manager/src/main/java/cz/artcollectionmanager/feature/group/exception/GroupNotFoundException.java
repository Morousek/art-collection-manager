package cz.artcollectionmanager.feature.group.exception;

import cz.artcollectionmanager.common.exception.AppException;
import org.springframework.http.HttpStatus;

public class GroupNotFoundException extends AppException {

    @Override
    public String getCode() {
        return "GROUP_NOT_FOUND";
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.NOT_FOUND;
    }
}
