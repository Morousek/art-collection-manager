package cz.artcollectionmanager.feature.loan.controller;

import cz.artcollectionmanager.common.dto.PageResponse;
import cz.artcollectionmanager.feature.loan.dto.*;
import cz.artcollectionmanager.feature.loan.model.LoanType;
import cz.artcollectionmanager.feature.loan.service.LoanService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * REST endpoints for managing loans.
 */
@Tag(name = "Loans", description = "Loan records for outgoing and incoming item movements.")
@RestController
@RequiredArgsConstructor
public class LoanController {

    private final LoanService loanService;

    @Operation(summary = "List loans with optional filters.")
    @ApiResponse(responseCode = "200", description = "Loans returned.")
    @GetMapping("/loans")
    public PageResponse<LoanListItemResponse> getAll(
            @Parameter(description = "Filter by loan type (OUTGOING or INCOMING).") @RequestParam(required = false) LoanType loanType,
            @Parameter(description = "Filter by status (ACTIVE, OVERDUE, RETURNED).") @RequestParam(required = false) String status,
            @PageableDefault(size = 20, sort = "loanedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return loanService.getAll(loanType, status, pageable);
    }

    @Operation(summary = "Get a loan by ID.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Loan found."),
            @ApiResponse(responseCode = "404", description = "Loan not found.")
    })
    @GetMapping("/loans/{id}")
    public LoanResponse getById(@PathVariable UUID id) {
        return loanService.getById(id);
    }

    @Operation(summary = "Get all loans for a specific item.")
    @ApiResponse(responseCode = "200", description = "Loans returned.")
    @GetMapping("/items/{itemId}/loans")
    public List<ItemLoanSummaryResponse> getByItem(@PathVariable UUID itemId) {
        return loanService.getByItem(itemId);
    }

    @Operation(summary = "Get all loans for a specific counterparty.")
    @ApiResponse(responseCode = "200", description = "Loans returned.")
    @GetMapping("/counterparties/{counterpartyId}/loans")
    public List<LoanListItemResponse> getByCounterparty(@PathVariable UUID counterpartyId) {
        return loanService.getByCounterparty(counterpartyId);
    }

    @Operation(summary = "Create a new loan with items.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Loan created."),
            @ApiResponse(responseCode = "400", description = "Validation error."),
            @ApiResponse(responseCode = "404", description = "Counterparty or item not found."),
            @ApiResponse(responseCode = "409", description = "Item already on active outgoing loan.")
    })
    @PostMapping("/loans")
    @ResponseStatus(HttpStatus.CREATED)
    public LoanResponse create(@Valid @RequestBody CreateLoanRequest request) {
        return loanService.create(request);
    }

    @Operation(summary = "Update loan metadata (dates, purpose, notes).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Loan updated."),
            @ApiResponse(responseCode = "404", description = "Loan not found.")
    })
    @PatchMapping("/loans/{id}")
    public LoanResponse update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateLoanRequest request) {
        return loanService.update(id, request);
    }

    @Operation(summary = "Mark the entire loan as returned (closes all active items).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Loan returned."),
            @ApiResponse(responseCode = "404", description = "Loan not found."),
            @ApiResponse(responseCode = "409", description = "Loan already closed.")
    })
    @PostMapping("/loans/{id}/return")
    public LoanResponse returnLoan(
            @PathVariable UUID id,
            @RequestBody(required = false) ReturnLoanRequest request) {
        return loanService.returnLoan(id, request != null ? request : new ReturnLoanRequest(null));
    }

    @Operation(summary = "Mark a single loan item as returned (partial return).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Loan item returned."),
            @ApiResponse(responseCode = "404", description = "Loan or loan item not found."),
            @ApiResponse(responseCode = "409", description = "Loan already closed.")
    })
    @PostMapping("/loans/{id}/items/{loanItemId}/return")
    public LoanResponse returnLoanItem(
            @PathVariable UUID id,
            @PathVariable UUID loanItemId,
            @RequestBody(required = false) ReturnLoanRequest request) {
        return loanService.returnLoanItem(id, loanItemId, request != null ? request : new ReturnLoanRequest(null));
    }
}
