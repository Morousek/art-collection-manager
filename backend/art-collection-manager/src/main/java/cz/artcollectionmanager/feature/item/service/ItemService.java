package cz.artcollectionmanager.feature.item.service;

import cz.artcollectionmanager.common.tenant.TenantContext;
import cz.artcollectionmanager.common.storage.StorageService;
import cz.artcollectionmanager.common.storage.StorageCleanupScheduler;
import cz.artcollectionmanager.common.exception.ValidationErrorResponse;
import cz.artcollectionmanager.feature.collection.exception.CollectionNotFoundException;
import cz.artcollectionmanager.feature.collection.model.AttributeDataType;
import cz.artcollectionmanager.feature.collection.model.Collection;
import cz.artcollectionmanager.feature.collection.model.CollectionAttribute;
import cz.artcollectionmanager.feature.collection.model.CollectionAttributeOption;
import cz.artcollectionmanager.feature.collection.repository.CollectionAttributeRepository;
import cz.artcollectionmanager.feature.collection.repository.CollectionRepository;
import cz.artcollectionmanager.feature.creator.dto.CreatorSummary;
import cz.artcollectionmanager.feature.creator.dto.ItemCreatorResponse;
import cz.artcollectionmanager.feature.creator.repository.ItemCreatorRepository;
import cz.artcollectionmanager.feature.document.model.ItemDocument;
import cz.artcollectionmanager.feature.document.repository.ItemDocumentRepository;
import cz.artcollectionmanager.feature.item.dto.*;
import cz.artcollectionmanager.feature.item.exception.InvalidItemCustomValuesException;
import cz.artcollectionmanager.feature.item.exception.InventoryNumberConflictException;
import cz.artcollectionmanager.feature.item.exception.ItemNotFoundException;
import cz.artcollectionmanager.feature.item.mapper.ItemMapper;
import cz.artcollectionmanager.feature.item.model.Item;
import cz.artcollectionmanager.feature.item.model.ItemPhoto;
import cz.artcollectionmanager.feature.item.model.PhotoVariant;
import cz.artcollectionmanager.common.dto.PageResponse;
import cz.artcollectionmanager.feature.item.repository.ItemPhotoRepository;
import cz.artcollectionmanager.feature.item.repository.ItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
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
    private final ItemDocumentRepository documentRepository;
    private final ItemCreatorRepository itemCreatorRepository;
    private final ItemMapper itemMapper;
    private final StorageService storageService;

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
                .customValues(new HashMap<>())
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
            item.setCustomValues(validateAndNormalizeCustomValues(item.getCollection(), request.customValues()));
        }

        Item saved = itemRepository.save(item);
        List<ItemCreatorResponse> creators = itemMapper.toItemCreatorResponses(
                itemCreatorRepository.findByItemIdWithCreator(saved.getId()));
        return itemMapper.toResponse(saved, creators);
    }

    @Transactional
    public void delete(UUID id) {
        Item item = findItem(id);
        UUID orgId = TenantContext.get();
        StorageCleanupPlan cleanupPlan = collectStorageCleanupPlan(item.getId(), orgId);
        itemRepository.delete(item);
        scheduleStorageCleanupAfterCommit(cleanupPlan);
    }

    /**
     * Suggests a unique inventory number in the format {@code YYYY-NNN}.
     * The sequence is based on the highest existing number for the current year.
     */
    @Transactional(readOnly = true)
    public String suggestInventoryNumber() {
        String yearPrefix = "%d-".formatted(Year.now().getValue());
        int nextSequence = itemRepository.findMaxInventorySequenceForYear(TenantContext.get(), yearPrefix) + 1;
        return "%s%03d".formatted(yearPrefix, nextSequence);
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
                    .map(CollectionAttribute::getKey)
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

    private Map<String, Object> validateAndNormalizeCustomValues(Collection collection, Map<String, Object> rawValues) {
        Map<String, Object> values = rawValues != null ? rawValues : Map.of();
        List<CollectionAttribute> attributes = loadAttributesForCollection(collection);
        Map<String, CollectionAttribute> attributesByKey = attributes.stream()
                .collect(Collectors.toMap(CollectionAttribute::getKey, a -> a));

        List<ValidationErrorResponse.FieldError> errors = new ArrayList<>();
        Map<String, Object> normalized = new HashMap<>();

        values.forEach((key, value) -> {
            CollectionAttribute attribute = attributesByKey.get(key);
            if (attribute == null) {
                errors.add(fieldError(key, "UNKNOWN_ATTRIBUTE"));
                return;
            }

            if (isEmptyValue(value)) {
                return;
            }

            normalizeValue(attribute, value).ifPresentOrElse(
                    normalizedValue -> normalized.put(key, normalizedValue),
                    () -> errors.add(fieldError(key, validationErrorCode(attribute, value)))
            );
        });

        attributes.stream()
                .filter(CollectionAttribute::isRequired)
                .filter(attribute -> !normalized.containsKey(attribute.getKey()))
                .forEach(attribute -> errors.add(fieldError(attribute.getKey(), "REQUIRED")));

        if (!errors.isEmpty()) {
            throw new InvalidItemCustomValuesException(errors);
        }

        return normalized;
    }

    private List<CollectionAttribute> loadAttributesForCollection(Collection collection) {
        UUID rootId = collection.getRootCollectionId() != null ? collection.getRootCollectionId() : collection.getId();
        return attributeRepository.findByCollectionIdOrderByPosition(rootId);
    }

    private Optional<Object> normalizeValue(CollectionAttribute attribute, Object value) {
        return switch (attribute.getDataType()) {
            case TEXT -> value instanceof String s ? Optional.of(s) : Optional.empty();
            case NUMBER -> normalizeNumber(value);
            case DATE -> normalizeDate(value);
            case SELECT -> normalizeSelect(attribute, value);
            case BOOLEAN -> value instanceof Boolean b ? Optional.of(b) : Optional.empty();
        };
    }

    private Optional<Object> normalizeNumber(Object value) {
        if (value instanceof Number number) {
            return Optional.of(new BigDecimal(number.toString()));
        }
        if (value instanceof String s) {
            try {
                return Optional.of(new BigDecimal(s.trim()));
            } catch (NumberFormatException ex) {
                return Optional.empty();
            }
        }
        return Optional.empty();
    }

    private Optional<Object> normalizeDate(Object value) {
        if (!(value instanceof String s)) {
            return Optional.empty();
        }
        try {
            return Optional.of(LocalDate.parse(s).toString());
        } catch (DateTimeParseException ex) {
            return Optional.empty();
        }
    }

    private Optional<Object> normalizeSelect(CollectionAttribute attribute, Object value) {
        if (!(value instanceof String s)) {
            return Optional.empty();
        }
        Set<String> allowedValues = attribute.getOptions().stream()
                .map(CollectionAttributeOption::getValue)
                .collect(Collectors.toSet());
        return allowedValues.contains(s) ? Optional.of(s) : Optional.empty();
    }

    private boolean isEmptyValue(Object value) {
        return value == null || (value instanceof String s && s.isBlank());
    }

    private String validationErrorCode(CollectionAttribute attribute, Object value) {
        if (attribute.getDataType() == AttributeDataType.SELECT && value instanceof String) {
            return "INVALID_OPTION";
        }
        return "INVALID_TYPE";
    }

    private ValidationErrorResponse.FieldError fieldError(String key, String code) {
        return new ValidationErrorResponse.FieldError("customValues." + key, code);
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

    private StorageCleanupPlan collectStorageCleanupPlan(UUID itemId, UUID orgId) {
        List<String> variantNames = Arrays.stream(PhotoVariant.values())
                .map(PhotoVariant::getKey)
                .toList();

        List<String> photoKeys = photoRepository.findByItemIdAndOrganizationId(itemId, orgId).stream()
                .map(ItemPhoto::getStorageKey)
                .filter(Objects::nonNull)
                .toList();

        List<String> documentKeys = documentRepository.findByItemIdAndOrganizationId(itemId, orgId).stream()
                .map(ItemDocument::getStorageKey)
                .filter(Objects::nonNull)
                .toList();

        return new StorageCleanupPlan(photoKeys, documentKeys, variantNames);
    }

    private void scheduleStorageCleanupAfterCommit(StorageCleanupPlan cleanupPlan) {
        StorageCleanupScheduler.afterCommit(() -> {
            cleanupPlan.photoKeys().forEach(key -> storageService.deleteWithVariants(key, cleanupPlan.variantNames()));
            cleanupPlan.documentKeys().forEach(storageService::deleteFile);
        });
    }

    private record StorageCleanupPlan(List<String> photoKeys, List<String> documentKeys, List<String> variantNames) {
    }
}
