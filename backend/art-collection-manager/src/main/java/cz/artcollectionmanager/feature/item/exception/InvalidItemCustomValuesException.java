package cz.artcollectionmanager.feature.item.exception;

import cz.artcollectionmanager.common.exception.ValidationAppException;
import cz.artcollectionmanager.common.exception.ValidationErrorResponse;

import java.util.List;

public class InvalidItemCustomValuesException extends ValidationAppException {

    public InvalidItemCustomValuesException(List<ValidationErrorResponse.FieldError> errors) {
        super(errors);
    }
}
