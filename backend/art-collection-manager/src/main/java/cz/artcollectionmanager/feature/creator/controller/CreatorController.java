package cz.artcollectionmanager.feature.creator.controller;

import cz.artcollectionmanager.common.dto.PageResponse;
import cz.artcollectionmanager.feature.creator.dto.*;
import cz.artcollectionmanager.feature.creator.service.CreatorService;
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
 * REST endpoints for managing creators (authors/organizations).
 */
@Tag(name = "Creators", description = "Creator (author or organization) management and search.")
@RestController
@RequestMapping("/creators")
@RequiredArgsConstructor
public class CreatorController {

    private final CreatorService creatorService;

    @Operation(summary = "List all creators with optional search and pagination.")
    @ApiResponse(responseCode = "200", description = "Creators returned.")
    @GetMapping
    public PageResponse<CreatorResponse> getAll(
            @Parameter(description = "Search query (name, first name, last name).") @RequestParam(required = false) String query,
            @PageableDefault(size = 20, sort = "name", direction = Sort.Direction.ASC) Pageable pageable) {
        return creatorService.getAll(query, pageable);
    }

    @Operation(summary = "Suggest creators matching a search query (max 5 results).")
    @ApiResponse(responseCode = "200", description = "Suggestions returned.")
    @GetMapping("/suggest")
    public List<CreatorSuggestResponse> suggest(
            @Parameter(description = "Search query.") @RequestParam String query) {
        return creatorService.suggest(query);
    }

    @Operation(summary = "Get a creator by ID.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Creator found."),
            @ApiResponse(responseCode = "404", description = "Creator not found.")
    })
    @GetMapping("/{id}")
    public CreatorResponse getById(@PathVariable UUID id) {
        return creatorService.getById(id);
    }

    @Operation(summary = "Create a new creator.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Creator created."),
            @ApiResponse(responseCode = "400", description = "Validation error.")
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreatorResponse create(@Valid @RequestBody CreateCreatorRequest request) {
        return creatorService.create(request);
    }

    @Operation(summary = "Update an existing creator.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Creator updated."),
            @ApiResponse(responseCode = "404", description = "Creator not found.")
    })
    @PatchMapping("/{id}")
    public CreatorResponse update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateCreatorRequest request) {
        return creatorService.update(id, request);
    }

    @Operation(summary = "Delete a creator.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Creator deleted."),
            @ApiResponse(responseCode = "404", description = "Creator not found.")
    })
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        creatorService.delete(id);
    }
}
