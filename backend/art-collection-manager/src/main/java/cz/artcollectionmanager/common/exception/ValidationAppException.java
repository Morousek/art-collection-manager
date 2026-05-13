package cz.artcollectionmanager.common.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

import java.util.List;

@Getter
public abstract class ValidationAppException extends AppException {

    private final List<ValidationErrorResponse.FieldError> errors;

    protected ValidationAppException(List<ValidationErrorResponse.FieldError> errors) {
        this.errors = errors;
    }

    @Override
    public String getCode() {
        return "VALIDATION_ERROR";
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.BAD_REQUEST;
    }
}
