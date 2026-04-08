package cz.artcollectionmanager.feature.counterparty.controller;

import cz.artcollectionmanager.feature.counterparty.dto.*;
import cz.artcollectionmanager.feature.counterparty.service.CounterpartyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * REST endpoints for managing counterparties (persons or organizations involved in loans).
 */
@Tag(name = "Counterparties")
@RestController
@RequestMapping("/counterparties")
@RequiredArgsConstructor
public class CounterpartyController {

    private final CounterpartyService counterpartyService;

    @Operation(summary = "Suggest counterparties matching a search query (max 5 results).")
    @ApiResponse(responseCode = "200", description = "Suggestions returned.")
    @GetMapping("/suggest")
    public List<CounterpartySummaryResponse> suggest(
            @Parameter(description = "Search query.") @RequestParam String query) {
        return counterpartyService.suggest(query);
    }

    @Operation(summary = "Get a counterparty by ID.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Counterparty found."),
            @ApiResponse(responseCode = "404", description = "Counterparty not found.")
    })
    @GetMapping("/{id}")
    public CounterpartyResponse getById(@PathVariable UUID id) {
        return counterpartyService.getById(id);
    }

    @Operation(summary = "Create a new counterparty.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Counterparty created."),
            @ApiResponse(responseCode = "400", description = "Validation error.")
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CounterpartyResponse create(@Valid @RequestBody CreateCounterpartyRequest request) {
        return counterpartyService.create(request);
    }

    @Operation(summary = "Update an existing counterparty.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Counterparty updated."),
            @ApiResponse(responseCode = "404", description = "Counterparty not found.")
    })
    @PatchMapping("/{id}")
    public CounterpartyResponse update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateCounterpartyRequest request) {
        return counterpartyService.update(id, request);
    }

    @Operation(summary = "Delete a counterparty.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Counterparty deleted."),
            @ApiResponse(responseCode = "404", description = "Counterparty not found."),
            @ApiResponse(responseCode = "409", description = "Counterparty has existing loans.")
    })
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        counterpartyService.delete(id);
    }
}
