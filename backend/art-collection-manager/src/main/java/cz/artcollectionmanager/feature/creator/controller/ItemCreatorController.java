package cz.artcollectionmanager.feature.creator.controller;

import cz.artcollectionmanager.feature.creator.dto.AddItemCreatorRequest;
import cz.artcollectionmanager.feature.creator.dto.ItemCreatorResponse;
import cz.artcollectionmanager.feature.creator.service.ItemCreatorService;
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
 * REST endpoints for managing creator assignments to items.
 * Tenant isolation is enforced at the service layer via {@link cz.artcollectionmanager.common.tenant.TenantContext}.
 */
@Tag(name = "Item Creators")
@RestController
@RequiredArgsConstructor
public class ItemCreatorController {

    private final ItemCreatorService itemCreatorService;

    @Operation(summary = "List all creators assigned to an item.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Creators returned."),
            @ApiResponse(responseCode = "404", description = "Item not found.")
    })
    @GetMapping("/items/{itemId}/creators")
    public List<ItemCreatorResponse> getAll(
            @Parameter(description = "Item ID.") @PathVariable UUID itemId) {
        return itemCreatorService.getAll(itemId);
    }

    @Operation(summary = "Assign a creator to an item.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Creator assigned."),
            @ApiResponse(responseCode = "404", description = "Item or creator not found."),
            @ApiResponse(responseCode = "409", description = "Creator already assigned to this item (ITEM_CREATOR_ALREADY_EXISTS).")
    })
    @PostMapping("/items/{itemId}/creators")
    @ResponseStatus(HttpStatus.CREATED)
    public ItemCreatorResponse add(
            @Parameter(description = "Item ID.") @PathVariable UUID itemId,
            @Valid @RequestBody AddItemCreatorRequest request) {
        return itemCreatorService.add(itemId, request);
    }

    @Operation(summary = "Remove a creator from an item.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Creator removed."),
            @ApiResponse(responseCode = "404", description = "Assignment not found.")
    })
    @DeleteMapping("/items/{itemId}/creators/{creatorId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(
            @Parameter(description = "Item ID.") @PathVariable UUID itemId,
            @Parameter(description = "Creator ID.") @PathVariable UUID creatorId) {
        itemCreatorService.remove(itemId, creatorId);
    }
}
