package cz.artcollectionmanager.feature.collection.controller;

import cz.artcollectionmanager.feature.collection.dto.*;
import cz.artcollectionmanager.feature.collection.service.CollectionService;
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
 * REST endpoints for collections and their custom attribute definitions.
 * Tenant isolation is enforced at the service layer via {@link cz.artcollectionmanager.common.tenant.TenantContext}.
 */
@Tag(name = "Collections")
@RestController
@RequestMapping("/collections")
@RequiredArgsConstructor
public class CollectionController {

    private final CollectionService collectionService;

    // ── Collections ───────────────────────────────────────────────────────────

    @Operation(summary = "List all collections for the current tenant.")
    @GetMapping
    public List<CollectionResponse> getAll() {
        return collectionService.getAll();
    }

    @Operation(summary = "Create a new collection.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Collection created."),
            @ApiResponse(responseCode = "400", description = "Validation error."),
            @ApiResponse(responseCode = "404", description = "Parent collection not found.")
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CollectionResponse create(@Valid @RequestBody CreateCollectionRequest request) {
        return collectionService.create(request);
    }

    @Operation(summary = "Get a collection by ID.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Collection found."),
            @ApiResponse(responseCode = "404", description = "Collection not found.")
    })
    @GetMapping("/{id}")
    public CollectionResponse getById(
            @Parameter(description = "Collection ID.") @PathVariable UUID id) {
        return collectionService.getById(id);
    }

    @Operation(summary = "Update a collection.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Collection updated."),
            @ApiResponse(responseCode = "400", description = "Validation error."),
            @ApiResponse(responseCode = "404", description = "Collection not found.")
    })
    @PutMapping("/{id}")
    public CollectionResponse update(
            @Parameter(description = "Collection ID.") @PathVariable UUID id,
            @Valid @RequestBody UpdateCollectionRequest request) {
        return collectionService.update(id, request);
    }

    @Operation(summary = "Delete a collection.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Collection deleted."),
            @ApiResponse(responseCode = "404", description = "Collection not found."),
            @ApiResponse(responseCode = "422", description = "Collection is not empty (contains subcollections or items).")
    })
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @Parameter(description = "Collection ID.") @PathVariable UUID id) {
        collectionService.delete(id);
    }

    // ── Attributes ────────────────────────────────────────────────────────────

    @Operation(summary = "List all custom attribute definitions for a collection.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Attributes returned."),
            @ApiResponse(responseCode = "404", description = "Collection not found.")
    })
    @GetMapping("/{id}/attributes")
    public List<CollectionAttributeResponse> getAttributes(
            @Parameter(description = "Collection ID.") @PathVariable UUID id) {
        return collectionService.getAttributes(id);
    }

    @Operation(summary = "Add a custom attribute definition to a collection.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Attribute created."),
            @ApiResponse(responseCode = "400", description = "Validation error."),
            @ApiResponse(responseCode = "404", description = "Collection not found.")
    })
    @PostMapping("/{id}/attributes")
    @ResponseStatus(HttpStatus.CREATED)
    public CollectionAttributeResponse createAttribute(
            @Parameter(description = "Collection ID.") @PathVariable UUID id,
            @Valid @RequestBody CreateAttributeRequest request) {
        return collectionService.createAttribute(id, request);
    }

    @Operation(summary = "Update a custom attribute definition.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Attribute updated."),
            @ApiResponse(responseCode = "400", description = "Validation error."),
            @ApiResponse(responseCode = "404", description = "Collection or attribute not found.")
    })
    @PutMapping("/{id}/attributes/{attrId}")
    public CollectionAttributeResponse updateAttribute(
            @Parameter(description = "Collection ID.") @PathVariable UUID id,
            @Parameter(description = "Attribute ID.") @PathVariable UUID attrId,
            @Valid @RequestBody UpdateAttributeRequest request) {
        return collectionService.updateAttribute(id, attrId, request);
    }

    @Operation(summary = "Delete a custom attribute definition.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Attribute deleted."),
            @ApiResponse(responseCode = "404", description = "Collection or attribute not found.")
    })
    @DeleteMapping("/{id}/attributes/{attrId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAttribute(
            @Parameter(description = "Collection ID.") @PathVariable UUID id,
            @Parameter(description = "Attribute ID.") @PathVariable UUID attrId) {
        collectionService.deleteAttribute(id, attrId);
    }

    @Operation(summary = "Reorder custom attribute definitions for a collection.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Attributes reordered."),
            @ApiResponse(responseCode = "400", description = "Validation error."),
            @ApiResponse(responseCode = "404", description = "Collection not found.")
    })
    @PatchMapping("/{id}/attributes/reorder")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reorderAttributes(
            @Parameter(description = "Collection ID.") @PathVariable UUID id,
            @Valid @RequestBody ReorderAttributesRequest request) {
        collectionService.reorderAttributes(id, request);
    }
}
