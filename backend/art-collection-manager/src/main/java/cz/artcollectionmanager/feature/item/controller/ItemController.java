package cz.artcollectionmanager.feature.item.controller;

import cz.artcollectionmanager.feature.item.dto.*;
import cz.artcollectionmanager.feature.item.service.ItemService;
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
 * REST endpoints for item management.
 * Tenant isolation is enforced at the service layer via {@link cz.artcollectionmanager.common.tenant.TenantContext}.
 */
@Tag(name = "Items")
@RestController
@RequiredArgsConstructor
public class ItemController {

    private final ItemService itemService;

    // ── Items ─────────────────────────────────────────────────────────────────

    @Operation(summary = "List items in a collection.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Items returned."),
            @ApiResponse(responseCode = "404", description = "Collection not found.")
    })
    @GetMapping("/collections/{collectionId}/items")
    public List<ItemListItemResponse> getAll(
            @Parameter(description = "Collection ID.") @PathVariable UUID collectionId,
            @Parameter(description = "When true, returns items from all descendant subcollections as well.")
            @RequestParam(defaultValue = "false") boolean recursive) {
        return itemService.getAll(collectionId, recursive);
    }

    @Operation(summary = "Get an item by ID.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Item found."),
            @ApiResponse(responseCode = "404", description = "Item not found.")
    })
    @GetMapping("/items/{id}")
    public ItemResponse getById(
            @Parameter(description = "Item ID.") @PathVariable UUID id) {
        return itemService.getById(id);
    }

    @Operation(summary = "Create a new item in a collection.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Item created."),
            @ApiResponse(responseCode = "400", description = "Validation error."),
            @ApiResponse(responseCode = "404", description = "Collection not found."),
            @ApiResponse(responseCode = "409", description = "Inventory number already in use.")
    })
    @PostMapping("/collections/{collectionId}/items")
    @ResponseStatus(HttpStatus.CREATED)
    public ItemResponse create(
            @Parameter(description = "Collection ID.") @PathVariable UUID collectionId,
            @Valid @RequestBody CreateItemRequest request) {
        return itemService.create(collectionId, request);
    }

    @Operation(summary = "Update an item.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Item updated."),
            @ApiResponse(responseCode = "400", description = "Validation error."),
            @ApiResponse(responseCode = "404", description = "Item not found."),
            @ApiResponse(responseCode = "409", description = "Inventory number already in use.")
    })
    @PatchMapping("/items/{id}")
    public ItemResponse update(
            @Parameter(description = "Item ID.") @PathVariable UUID id,
            @Valid @RequestBody UpdateItemRequest request) {
        return itemService.update(id, request);
    }

    @Operation(summary = "Delete an item.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Item deleted."),
            @ApiResponse(responseCode = "404", description = "Item not found.")
    })
    @DeleteMapping("/items/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @Parameter(description = "Item ID.") @PathVariable UUID id) {
        itemService.delete(id);
    }

    // ── Utility ───────────────────────────────────────────────────────────────

    @Operation(summary = "Suggest a unique inventory number for a new item.")
    @GetMapping("/items/inventory-number/suggest")
    public String suggestInventoryNumber() {
        return itemService.suggestInventoryNumber();
    }

    // ── Transfer ──────────────────────────────────────────────────────────────

    @Operation(summary = "Transfer an item to a different collection.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Item transferred."),
            @ApiResponse(responseCode = "400", description = "Validation error."),
            @ApiResponse(responseCode = "404", description = "Item or target collection not found.")
    })
    @PostMapping("/items/{id}/transfer")
    public TransferItemResponse transfer(
            @Parameter(description = "Item ID.") @PathVariable UUID id,
            @Valid @RequestBody TransferItemRequest request) {
        return itemService.transfer(id, request);
    }
}
