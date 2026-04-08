package cz.artcollectionmanager.feature.loan.exception;

import cz.artcollectionmanager.common.exception.AppException;
import org.springframework.http.HttpStatus;

public class LoanNotFoundException extends AppException {

    @Override
    public String getCode() {
        return "LOAN_NOT_FOUND";
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.NOT_FOUND;
    }
}
