package cz.artcollectionmanager.feature.collection.controller;

import cz.artcollectionmanager.feature.collection.dto.*;
import cz.artcollectionmanager.feature.collection.service.CollectionService;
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
@RestController
@RequestMapping("/collections")
@RequiredArgsConstructor
public class CollectionController {

    private final CollectionService collectionService;

    // ── Collections ───────────────────────────────────────────────────────────

    @GetMapping
    public List<CollectionResponse> getAll() {
        return collectionService.getAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CollectionResponse create(@Valid @RequestBody CreateCollectionRequest request) {
        return collectionService.create(request);
    }

    @GetMapping("/{id}")
    public CollectionResponse getById(@PathVariable UUID id) {
        return collectionService.getById(id);
    }

    @PutMapping("/{id}")
    public CollectionResponse update(@PathVariable UUID id,
                                     @Valid @RequestBody UpdateCollectionRequest request) {
        return collectionService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        collectionService.delete(id);
    }

    // ── Attributes ────────────────────────────────────────────────────────────

    @GetMapping("/{id}/attributes")
    public List<CollectionAttributeResponse> getAttributes(@PathVariable UUID id) {
        return collectionService.getAttributes(id);
    }

    @PostMapping("/{id}/attributes")
    @ResponseStatus(HttpStatus.CREATED)
    public CollectionAttributeResponse createAttribute(@PathVariable UUID id,
                                                       @Valid @RequestBody CreateAttributeRequest request) {
        return collectionService.createAttribute(id, request);
    }

    @PutMapping("/{id}/attributes/{attrId}")
    public CollectionAttributeResponse updateAttribute(@PathVariable UUID id,
                                                       @PathVariable UUID attrId,
                                                       @Valid @RequestBody UpdateAttributeRequest request) {
        return collectionService.updateAttribute(id, attrId, request);
    }

    @DeleteMapping("/{id}/attributes/{attrId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAttribute(@PathVariable UUID id, @PathVariable UUID attrId) {
        collectionService.deleteAttribute(id, attrId);
    }

    @PatchMapping("/{id}/attributes/reorder")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reorderAttributes(@PathVariable UUID id,
                                  @Valid @RequestBody ReorderAttributesRequest request) {
        collectionService.reorderAttributes(id, request);
    }
}
