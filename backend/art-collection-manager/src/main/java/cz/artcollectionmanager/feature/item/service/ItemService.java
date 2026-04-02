package cz.artcollectionmanager.feature.item.service;

import cz.artcollectionmanager.common.tenant.TenantContext;
import cz.artcollectionmanager.feature.collection.exception.CollectionNotFoundException;
import cz.artcollectionmanager.feature.collection.model.Collection;
import cz.artcollectionmanager.feature.collection.model.CollectionAttribute;
import cz.artcollectionmanager.feature.collection.repository.CollectionAttributeRepository;
import cz.artcollectionmanager.feature.collection.repository.CollectionRepository;
import cz.artcollectionmanager.feature.creator.dto.CreatorSummary;
import cz.artcollectionmanager.feature.creator.dto.ItemCreatorResponse;
import cz.artcollectionmanager.feature.creator.repository.ItemCreatorRepository;
import cz.artcollectionmanager.feature.item.dto.*;
import cz.artcollectionmanager.feature.item.exception.InventoryNumberConflictException;
import cz.artcollectionmanager.feature.item.exception.ItemNotFoundException;
import cz.artcollectionmanager.feature.item.mapper.ItemMapper;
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
    private final ItemCreatorRepository itemCreatorRepository;
    private final ItemMapper itemMapper;

    // ── Queries ───────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public PageResponse<ItemListItemResponse> getAll(ItemSearchParams params, Pageable pageable) {
        UUID orgId = TenantContext.get();
        String query = params.normalizedQuery();
        Page<Item> page = params.hasQuery()
                ? itemRepository.search(orgId, query, PageRequest.of(pageable.getPageNumber(), pageable.getPageSize()))
                : itemRepository.findByOrganizationId(orgId, pageable);

        List<Item> items = page.getContent();
        Map<UUID, ItemListItemResponse.MainPhotoSummary> mainPhotos = loadMainPhotos(items);
        Map<UUID, List<CreatorSummary>> creators = loadCreators(items);

        return PageResponse.of(page.map(item -> itemMapper.toListResponse(item, mainPhotos, creators)));
    }

    @Transactional(readOnly = true)
    public List<ItemSuggestResponse> suggest(String query) {
        if (query == null || query.isBlank()) return List.of();
        UUID orgId = TenantContext.get();
        List<Item> items = itemRepository.suggest(orgId, query.strip());
        Map<UUID, ItemListItemResponse.MainPhotoSummary> photos = loadMainPhotos(items);
        return items.stream().map(item -> itemMapper.toSuggestResponse(item, photos)).toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<ItemListItemResponse> getByCollection(UUID collectionId, boolean recursive, Pageable pageable) {
        Collection collection = findCollection(collectionId);
        UUID orgId = TenantContext.get();

        Page<Item> page = recursive
                ? itemRepository.findByCollectionIdRecursive(collection.getId(), orgId,
                        PageRequest.of(pageable.getPageNumber(), pageable.getPageSize()))
                : itemRepository.findByCollectionIdAndOrganizationId(collection.getId(), orgId, pageable);

        List<Item> items = page.getContent();
        Map<UUID, ItemListItemResponse.MainPhotoSummary> mainPhotos = loadMainPhotos(items);
        Map<UUID, List<CreatorSummary>> creators = loadCreators(items);

        return PageResponse.of(page.map(item -> itemMapper.toListResponse(item, mainPhotos, creators)));
    }

    @Transactional(readOnly = true)
    public ItemResponse getById(UUID id) {
        Item item = findItem(id);
        List<ItemCreatorResponse> creators = itemMapper.toItemCreatorResponses(
                itemCreatorRepository.findByItemIdWithCreator(item.getId()));
        return itemMapper.toResponse(item, creators);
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

        return itemMapper.toResponse(itemRepository.save(item), List.of());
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

        Item saved = itemRepository.save(item);
        List<ItemCreatorResponse> creators = itemMapper.toItemCreatorResponses(
                itemCreatorRepository.findByItemIdWithCreator(saved.getId()));
        return itemMapper.toResponse(saved, creators);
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

        UUID sourceRoot = item.getCollection().getRootCollectionId();
        UUID targetRoot = target.getRootCollectionId();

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

    private Map<UUID, ItemListItemResponse.MainPhotoSummary> loadMainPhotos(List<Item> items) {
        if (items.isEmpty()) return Map.of();
        List<UUID> itemIds = items.stream().map(Item::getId).toList();
        return itemMapper.buildPhotoMap(photoRepository.findMainPhotosByItemIds(itemIds));
    }

    private Map<UUID, List<CreatorSummary>> loadCreators(List<Item> items) {
        if (items.isEmpty()) return Map.of();
        List<UUID> itemIds = items.stream().map(Item::getId).toList();
        return itemMapper.buildCreatorMap(itemCreatorRepository.findAllByItemIdsWithCreators(itemIds));
    }
}
