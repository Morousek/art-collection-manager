package cz.artcollectionmanager.common.exception;

import java.util.List;

public record ValidationErrorResponse(
        String code,
        int status,
        List<FieldError> errors
) {
    public record FieldError(String field, String code) {}
}
