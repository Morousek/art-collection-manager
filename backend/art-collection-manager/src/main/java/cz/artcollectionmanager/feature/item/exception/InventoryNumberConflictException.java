package cz.artcollectionmanager.feature.item.exception;

import cz.artcollectionmanager.common.exception.AppException;
import org.springframework.http.HttpStatus;

public class InventoryNumberConflictException extends AppException {

    @Override
    public String getCode() {
        return "INVENTORY_NUMBER_CONFLICT";
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.CONFLICT;
    }
}
