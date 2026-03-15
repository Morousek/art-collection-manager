package cz.artcollectionmanager.feature.item.controller;

import cz.artcollectionmanager.feature.item.dto.*;
import cz.artcollectionmanager.feature.item.service.ItemService;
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
@RestController
@RequiredArgsConstructor
public class ItemController {

    private final ItemService itemService;

    // ── Items ─────────────────────────────────────────────────────────────────

    @GetMapping("/collections/{collectionId}/items")
    public List<ItemListItemResponse> getAll(@PathVariable UUID collectionId) {
        return itemService.getAll(collectionId);
    }

    @GetMapping("/items/{id}")
    public ItemResponse getById(@PathVariable UUID id) {
        return itemService.getById(id);
    }

    @PostMapping("/collections/{collectionId}/items")
    @ResponseStatus(HttpStatus.CREATED)
    public ItemResponse create(@PathVariable UUID collectionId,
                               @Valid @RequestBody CreateItemRequest request) {
        return itemService.create(collectionId, request);
    }

    @PatchMapping("/items/{id}")
    public ItemResponse update(@PathVariable UUID id,
                               @Valid @RequestBody UpdateItemRequest request) {
        return itemService.update(id, request);
    }

    @DeleteMapping("/items/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        itemService.delete(id);
    }

    // ── Utility ───────────────────────────────────────────────────────────────

    @GetMapping("/items/inventory-number/suggest")
    public String suggestInventoryNumber() {
        return itemService.suggestInventoryNumber();
    }

    // ── Transfer ──────────────────────────────────────────────────────────────

    @PostMapping("/items/{id}/transfer")
    public TransferItemResponse transfer(@PathVariable UUID id,
                                         @Valid @RequestBody TransferItemRequest request) {
        return itemService.transfer(id, request);
    }
}
