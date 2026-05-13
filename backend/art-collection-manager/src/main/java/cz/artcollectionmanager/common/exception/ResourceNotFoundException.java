package cz.artcollectionmanager.common.exception;

import org.springframework.http.HttpStatus;

public class ResourceNotFoundException extends AppException {

    private final String code;

    public ResourceNotFoundException(String code) {
        this.code = code;
    }

    @Override
    public String getCode() {
        return code;
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.NOT_FOUND;
    }
}
