package cz.artcollectionmanager.feature.item.service;

import cz.artcollectionmanager.common.tenant.TenantContext;
import cz.artcollectionmanager.feature.collection.exception.CollectionNotFoundException;
import cz.artcollectionmanager.feature.collection.model.Collection;
import cz.artcollectionmanager.feature.collection.repository.CollectionAttributeRepository;
import cz.artcollectionmanager.feature.collection.repository.CollectionRepository;
import cz.artcollectionmanager.feature.item.dto.*;
import cz.artcollectionmanager.feature.item.exception.InventoryNumberConflictException;
import cz.artcollectionmanager.feature.item.exception.ItemNotFoundException;
import cz.artcollectionmanager.feature.item.model.Item;
import cz.artcollectionmanager.common.dto.PageResponse;
import cz.artcollectionmanager.feature.item.repository.ItemPhotoRepository;
import cz.artcollectionmanager.feature.item.repository.ItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Year;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Manages items within collections.
 * All operations are scoped to the current tenant via {@link TenantContext}.
 */
@Service
@RequiredArgsConstructor
public class ItemService {

    private final ItemRepository itemRepository;
    private final CollectionRepository collectionRepository;
    private final CollectionAttributeRepository attributeRepository;
    private final ItemPhotoRepository photoRepository;

    // ── Queries ───────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public PageResponse<ItemListItemResponse> getAll(ItemSearchParams params, Pageable pageable) {
        UUID orgId = TenantContext.get();
        String query = params.normalizedQuery();
        Page<Item> page = params.hasQuery()
                ? itemRepository.search(orgId, query, PageRequest.of(pageable.getPageNumber(), pageable.getPageSize()))
                : itemRepository.findByOrganizationId(orgId, pageable);
        Map<UUID, ItemListItemResponse.MainPhotoSummary> mainPhotos = loadMainPhotos(page.getContent());
        return PageResponse.of(page.map(item -> toListResponse(item, mainPhotos)));
    }

    @Transactional(readOnly = true)
    public List<ItemSuggestResponse> suggest(String query) {
        if (query == null || query.isBlank()) return List.of();
        UUID orgId = TenantContext.get();
        List<Item> items = itemRepository.suggest(orgId, query.strip());
        Map<UUID, ItemListItemResponse.MainPhotoSummary> photos = loadMainPhotos(items);
        return items.stream().map(item -> toSuggestResponse(item, photos)).toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<ItemListItemResponse> getByCollection(UUID collectionId, boolean recursive, Pageable pageable) {
        Collection collection = findCollection(collectionId);
        UUID orgId = TenantContext.get();

        // Native CTE query does not support Pageable sort (Spring appends Java field names, not SQL columns).
        // ORDER BY is hardcoded in the query itself, so we strip sort from Pageable here.
        Page<Item> page = recursive
                ? itemRepository.findByCollectionIdRecursive(collection.getId(), orgId,
                        PageRequest.of(pageable.getPageNumber(), pageable.getPageSize()))
                : itemRepository.findByCollectionIdAndOrganizationId(collection.getId(), orgId, pageable);

        Map<UUID, ItemListItemResponse.MainPhotoSummary> mainPhotos = loadMainPhotos(page.getContent());
        return PageResponse.of(page.map(item -> toListResponse(item, mainPhotos)));
    }

    @Transactional(readOnly = true)
    public ItemResponse getById(UUID id) {
        return toResponse(findItem(id));
    }

    // ── Commands ──────────────────────────────────────────────────────────────

    @Transactional
    public ItemResponse create(UUID collectionId, CreateItemRequest request) {
        Collection collection = findCollection(collectionId);
        validateInventoryNumber(request.inventoryNumber(), null);

        Item item = Item.builder()
                .organizationId(TenantContext.get())
                .collection(collection)
                .name(request.name())
                .inventoryNumber(request.inventoryNumber())
                .customValues(request.customValues() != null ? request.customValues() : new HashMap<>())
                .build();

        return toResponse(itemRepository.save(item));
    }

    @Transactional
    public ItemResponse update(UUID id, UpdateItemRequest request) {
        Item item = findItem(id);
        validateInventoryNumber(request.inventoryNumber(), id);

        item.setName(request.name());
        item.setInventoryNumber(request.inventoryNumber());
        if (request.customValues() != null) {
            item.setCustomValues(request.customValues());
        }

        return toResponse(itemRepository.save(item));
    }

    @Transactional
    public void delete(UUID id) {
        itemRepository.delete(findItem(id));
    }

    /**
     * Suggests a unique inventory number in the format {@code YYYY-NNN}.
     * The sequence is based on the total item count for the current organization.
     */
    @Transactional(readOnly = true)
    public String suggestInventoryNumber() {
        String year = String.valueOf(Year.now().getValue());
        long count = itemRepository.countByOrganizationId(TenantContext.get());
        return "%s-%03d".formatted(year, count + 1);
    }

    /**
     * Transfers an item to a different collection within the same organization.
     * Returns warnings when the target collection belongs to a different root
     * (i.e. has different attribute definitions).
     *
     * @throws CollectionNotFoundException if the target collection does not exist
     */
    @Transactional
    public TransferItemResponse transfer(UUID id, TransferItemRequest request) {
        Item item = findItem(id);
        Collection target = findCollection(request.targetCollectionId());

        List<String> warnings = new ArrayList<>();

        UUID sourceRoot = findRootId(item.getCollection());
        UUID targetRoot = findRootId(target);

        if (!sourceRoot.equals(targetRoot)) {
            Set<String> targetKeys = attributeRepository
                    .findByCollectionIdOrderByPosition(targetRoot)
                    .stream()
                    .map(a -> a.getKey())
                    .collect(Collectors.toSet());

            item.getCustomValues().keySet().stream()
                    .filter(k -> !targetKeys.contains(k))
                    .sorted()
                    .forEach(k -> warnings.add(
                            "Attribute '%s' is not defined in the target collection and will be ignored".formatted(k)
                    ));
        }

        item.setCollection(target);
        itemRepository.save(item);

        return new TransferItemResponse(warnings);
    }

    // ── Private ───────────────────────────────────────────────────────────────

    private Item findItem(UUID id) {
        return itemRepository.findByIdAndOrganizationId(id, TenantContext.get())
                .orElseThrow(ItemNotFoundException::new);
    }

    private Collection findCollection(UUID id) {
        return collectionRepository.findByIdAndOrganizationId(id, TenantContext.get())
                .orElseThrow(CollectionNotFoundException::new);
    }

    private void validateInventoryNumber(String inventoryNumber, UUID excludeId) {
        if (inventoryNumber == null) return;
        UUID orgId = TenantContext.get();
        UUID excludeOrNew = excludeId != null ? excludeId : new UUID(0, 0);
        if (itemRepository.existsByOrganizationIdAndInventoryNumberAndIdNot(orgId, inventoryNumber, excludeOrNew)) {
            throw new InventoryNumberConflictException();
        }
    }

    private UUID findRootId(Collection collection) {
        return collection.getRootCollectionId();
    }

    private ItemResponse toResponse(Item item) {
        return new ItemResponse(
                item.getId(),
                item.getName(),
                item.getInventoryNumber(),
                item.getCollection().getId(),
                item.getCustomValues(),
                item.getCreatedAt(),
                item.getUpdatedAt()
        );
    }

    private Map<UUID, ItemListItemResponse.MainPhotoSummary> loadMainPhotos(List<Item> items) {
        if (items.isEmpty()) return Map.of();
        List<UUID> itemIds = items.stream().map(Item::getId).toList();
        return photoRepository.findMainPhotosByItemIds(itemIds).stream()
                .collect(Collectors.toMap(
                        p -> p.getItem().getId(),
                        p -> new ItemListItemResponse.MainPhotoSummary(p.getId(), p.getVariants())
                ));
    }

    private ItemListItemResponse toListResponse(Item item, Map<UUID, ItemListItemResponse.MainPhotoSummary> mainPhotos) {
        return new ItemListItemResponse(
                item.getId(),
                item.getName(),
                item.getInventoryNumber(),
                item.getCreatedAt(),
                item.getCollection().getId(),
                item.getCollection().getName(),
                mainPhotos.get(item.getId())
        );
    }

    private ItemSuggestResponse toSuggestResponse(Item item, Map<UUID, ItemListItemResponse.MainPhotoSummary> photos) {
        ItemListItemResponse.MainPhotoSummary photo = photos.get(item.getId());
        String thumbnailUrl = photo != null ? photo.variants().get("thumb") : null;
        return new ItemSuggestResponse(
                item.getId(),
                item.getName(),
                item.getInventoryNumber(),
                item.getCollection().getName(),
                thumbnailUrl
        );
    }
}
