package cz.artcollectionmanager.common.exception;

import org.springframework.http.HttpStatus;

public abstract class AppException extends RuntimeException {

    public abstract String getCode();

    public abstract HttpStatus getStatus();
}
