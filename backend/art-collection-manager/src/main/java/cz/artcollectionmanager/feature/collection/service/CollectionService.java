package cz.artcollectionmanager.feature.collection.service;

import cz.artcollectionmanager.common.tenant.TenantContext;
import cz.artcollectionmanager.feature.collection.dto.*;
import cz.artcollectionmanager.feature.collection.exception.*;
import cz.artcollectionmanager.feature.collection.model.AttributeSection;
import cz.artcollectionmanager.feature.collection.model.SystemAttributeTemplates;
import cz.artcollectionmanager.feature.collection.model.*;
import cz.artcollectionmanager.feature.collection.repository.*;
import cz.artcollectionmanager.feature.item.repository.ItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Manages collections and their custom attribute definitions.
 * All operations are scoped to the current tenant via {@link TenantContext}.
 */
@Service
@RequiredArgsConstructor
public class CollectionService {

    private static final int MAX_NESTING_DEPTH = 5;

    private final CollectionRepository collectionRepository;
    private final CollectionAttributeRepository attributeRepository;
    private final CollectionAttributeOptionRepository optionRepository;

    // @Lazy breaks the circular dependency: CollectionService → ItemRepository → (nothing back)
    @Lazy
    @Autowired
    private ItemRepository itemRepository;

    // ── Collections ───────────────────────────────────────────────────────────

    /**
     * Returns all collections (including subcollections) for the current tenant.
     */
    @Transactional(readOnly = true)
    public List<CollectionResponse> getAll() {
        UUID orgId = TenantContext.get();
        List<Collection> collections = collectionRepository.findByOrganizationId(orgId);

        // TODO: itemCount a childCount jsou zbytečné na přehledu kolekcí — počty patří jen
        //       na detail kolekce (GET /collections/:id). Odebrat z tohoto endpointu,
        //       odstranit countItemsRecursiveByOrganizationId a countChildrenByOrganizationId
        //       a upravit CollectionResponse + frontend CollectionsPage.
        Map<UUID, Long> itemCounts = itemRepository.countItemsRecursiveByOrganizationId(orgId)
                .stream()
                .collect(Collectors.toMap(
                        r -> (UUID) r[0],
                        r -> ((Number) r[1]).longValue()
                ));

        Map<UUID, Long> childCounts = collectionRepository.countChildrenByOrganizationId(orgId)
                .stream()
                .collect(Collectors.toMap(
                        r -> (UUID) r[0],
                        r -> ((Number) r[1]).longValue()
                ));

        return collections.stream()
                .map(c -> toResponse(c,
                        itemCounts.getOrDefault(c.getId(), 0L),
                        childCounts.getOrDefault(c.getId(), 0L)))
                .toList();
    }

    /**
     * @throws CollectionNotFoundException if the collection does not exist or belongs to a different tenant
     */
    @Transactional(readOnly = true)
    public CollectionResponse getById(UUID id) {
        Collection c = findCollection(id);
        UUID orgId = TenantContext.get();
        long itemCount = itemRepository.countByCollectionIdRecursive(c.getId(), orgId);
        long childCount = collectionRepository.countByParentId(c.getId());
        return toResponse(c, itemCount, childCount);
    }

    /**
     * Creates a root collection or a subcollection if {@code parentId} is provided.
     *
     * @throws CollectionNotFoundException if {@code parentId} is set but not found within the current tenant
     */
    @Transactional
    public CollectionResponse create(CreateCollectionRequest request) {
        Collection parent = null;
        if (request.parentId() != null) {
            parent = findCollection(request.parentId());
            if (parent.getType() != request.type()) {
                throw new CollectionTypeMismatchException();
            }
            if (calculateDepth(parent) >= MAX_NESTING_DEPTH - 1) {
                throw new CollectionDepthExceededException();
            }
        }

        UUID rootCollectionId = (parent != null) ? parent.getRootCollectionId() : null;

        Collection collection = Collection.builder()
                .name(request.name())
                .description(request.description())
                .type(request.type())
                .organizationId(TenantContext.get())
                .parent(parent)
                .rootCollectionId(rootCollectionId)
                .build();

        Collection saved = collectionRepository.save(collection);

        if (parent == null) {
            saved.setRootCollectionId(saved.getId());
            saved = collectionRepository.save(saved);
            attributeRepository.saveAll(SystemAttributeTemplates.forType(saved.getType(), saved));
        }

        return toResponse(saved, 0L, 0L);
    }

    /**
     * @throws CollectionNotFoundException if the collection does not exist or belongs to a different tenant
     */
    @Transactional
    public CollectionResponse update(UUID id, UpdateCollectionRequest request) {
        Collection collection = findCollection(id);
        collection.setName(request.name());
        collection.setDescription(request.description());
        collection.setType(request.type());
        return toResponse(collectionRepository.save(collection), 0L, 0L);
    }

    /**
     * Permanently deletes the collection along with all its subcollections, attributes, and options.
     * Deletion is blocked if the collection or any descendant contains items.
     *
     * @throws CollectionNotFoundException  if the collection does not exist or belongs to a different tenant
     * @throws CollectionNotEmptyException  if the collection or any descendant contains items
     */
    @Transactional
    public void delete(UUID id) {
        Collection collection = findCollection(id);
        Set<UUID> subtreeIds = collectSubtreeIds(collection);
        if (itemRepository.existsByCollectionIdIn(subtreeIds)) {
            throw new CollectionNotEmptyException();
        }
        deleteRecursively(collection);
    }

    // ── Attributes ────────────────────────────────────────────────────────────

    /**
     * Returns all custom attribute definitions for the given collection, ordered by position.
     *
     * @throws CollectionNotFoundException if the collection does not exist or belongs to a different tenant
     */
    @Transactional(readOnly = true)
    public List<CollectionAttributeResponse> getAttributes(UUID collectionId) {
        Collection collection = findCollection(collectionId);
        return attributeRepository.findByCollectionIdOrderByPosition(collection.getRootCollectionId())
                .stream()
                .map(this::toAttributeResponse)
                .toList();
    }

    /**
     * Adds a new custom attribute to a collection. The key is auto-generated from the name
     * and must be unique within the collection.
     *
     * @throws CollectionNotFoundException     if the collection does not exist or belongs to a different tenant
     * @throws DuplicateAttributeKeyException  if a generated key already exists in this collection
     */
    @Transactional
    public CollectionAttributeResponse createAttribute(UUID collectionId, CreateAttributeRequest request) {
        Collection collection = findCollection(collectionId);

        String key = generateKey(request.name());
        if (attributeRepository.existsByCollectionIdAndKey(collectionId, key)) {
            throw new DuplicateAttributeKeyException();
        }

        // Append to end — position equals the current count (0-indexed).
        int position = attributeRepository.countByCollectionId(collectionId);

        CollectionAttribute attribute = CollectionAttribute.builder()
                .collection(collection)
                .name(request.name())
                .key(key)
                .dataType(request.dataType())
                .required(request.required())
                .position(position)
                .section(request.section() != null ? request.section() : AttributeSection.OTHER)
                .build();

        attributeRepository.save(attribute);
        saveOptions(attribute, request.options());

        return toAttributeResponse(attribute);
    }

    /**
     * Updates the display name, required flag and (for SELECT type) the list of options.
     * The {@code dataType} and {@code key} are immutable after creation.
     *
     * @throws CollectionNotFoundException          if the collection does not exist or belongs to a different tenant
     * @throws CollectionAttributeNotFoundException if the attribute does not belong to this collection
     */
    @Transactional
    public CollectionAttributeResponse updateAttribute(UUID collectionId, UUID attrId, UpdateAttributeRequest request) {
        findCollection(collectionId);
        CollectionAttribute attribute = findAttribute(attrId, collectionId);

        if (attribute.isSystem()) {
            throw new SystemAttributeCannotBeUpdatedException();
        }

        attribute.setName(request.name());
        attribute.setRequired(request.required());
        if (request.section() != null) {
            attribute.setSection(request.section());
        }
        attributeRepository.save(attribute);

        // dataType is not updatable — only name, required and SELECT options can change.
        if (attribute.getDataType() == AttributeDataType.SELECT) {
            optionRepository.deleteByAttributeId(attrId);
            saveOptions(attribute, request.options());
        }

        return toAttributeResponse(attribute);
    }

    /**
     * Permanently deletes the attribute and its options.
     * System attributes cannot be deleted.
     * Existing JSONB values in items are not cleaned up until item management is implemented.
     *
     * @throws CollectionNotFoundException             if the collection does not exist or belongs to a different tenant
     * @throws CollectionAttributeNotFoundException    if the attribute does not belong to this collection
     * @throws SystemAttributeCannotBeDeletedException if the attribute is a system attribute
     */
    @Transactional
    public void deleteAttribute(UUID collectionId, UUID attrId) {
        findCollection(collectionId);
        CollectionAttribute attribute = findAttribute(attrId, collectionId);
        if (attribute.isSystem()) {
            throw new SystemAttributeCannotBeDeletedException();
        }
        optionRepository.deleteByAttributeId(attrId);
        attributeRepository.delete(attribute);
    }

    /**
     * Updates the position of each attribute. IDs that do not belong to this collection are silently ignored.
     *
     * @throws CollectionNotFoundException if the collection does not exist or belongs to a different tenant
     */
    @Transactional
    public void reorderAttributes(UUID collectionId, ReorderAttributesRequest request) {
        findCollection(collectionId);
        // Silently skips IDs that don't belong to this collection.
        request.items().forEach(item -> {
            attributeRepository.findByIdAndCollectionId(item.id(), collectionId).ifPresent(attr -> {
                attr.setPosition(item.position());
                attributeRepository.save(attr);
            });
        });
    }

    // ── Private ───────────────────────────────────────────────────────────────

    private Collection findCollection(UUID id) {
        return collectionRepository.findByIdAndOrganizationId(id, TenantContext.get())
                .orElseThrow(CollectionNotFoundException::new);
    }

    private CollectionAttribute findAttribute(UUID attrId, UUID collectionId) {
        return attributeRepository.findByIdAndCollectionId(attrId, collectionId)
                .orElseThrow(CollectionAttributeNotFoundException::new);
    }

    // Collects IDs of the collection and all its descendants.
    private Set<UUID> collectSubtreeIds(Collection collection) {
        Set<UUID> ids = new HashSet<>();
        ids.add(collection.getId());
        collectionRepository.findByParentId(collection.getId())
                .forEach(child -> ids.addAll(collectSubtreeIds(child)));
        return ids;
    }

    // Depth-first traversal — children are deleted before their parent to satisfy FK constraints.
    // Options must be removed before attributes for the same reason.
    private void deleteRecursively(Collection collection) {
        collectionRepository.findByParentId(collection.getId())
                .forEach(this::deleteRecursively);
        attributeRepository.findByCollectionIdOrderByPosition(collection.getId())
                .forEach(attr -> optionRepository.deleteByAttributeId(attr.getId()));
        attributeRepository.deleteByCollectionId(collection.getId());
        collectionRepository.delete(collection);
    }

    private void saveOptions(CollectionAttribute attribute, List<AttributeOptionDto> options) {
        if (options == null || attribute.getDataType() != AttributeDataType.SELECT) return;
        for (int i = 0; i < options.size(); i++) {
            AttributeOptionDto dto = options.get(i);
            optionRepository.save(CollectionAttributeOption.builder()
                    .attribute(attribute)
                    .label(dto.label())
                    .value(dto.value())
                    .position(i)
                    .build());
        }
    }

    private CollectionResponse toResponse(Collection c, long itemCount, long childCount) {
        return new CollectionResponse(
                c.getId(),
                c.getName(),
                c.getDescription(),
                c.getType(),
                c.getParent() != null ? c.getParent().getId() : null,
                c.getParent() != null ? c.getParent().getName() : null,
                c.getRootCollectionId(),
                childCount,
                itemCount,
                c.getCreatedAt(),
                c.getUpdatedAt()
        );
    }

    private CollectionAttributeResponse toAttributeResponse(CollectionAttribute a) {
        List<AttributeOptionDto> options = a.getDataType() == AttributeDataType.SELECT
                ? optionRepository.findByAttributeIdOrderByPosition(a.getId())
                    .stream()
                    .map(o -> new AttributeOptionDto(o.getLabel(), o.getValue()))
                    .toList()
                : List.of();

        return new CollectionAttributeResponse(
                a.getId(),
                a.getName(),
                a.getKey(),
                a.getDataType(),
                a.isRequired(),
                a.getPosition(),
                a.isSystem(),
                a.getSection(),
                options
        );
    }

    // Counts how many ancestors the collection has (root = 0, child of root = 1, ...).
    // Traverses up the parent chain; at most MAX_NESTING_DEPTH iterations.
    private int calculateDepth(Collection collection) {
        int depth = 0;
        Collection current = collection;
        while (current.getParent() != null) {
            depth++;
            UUID parentId = current.getParent().getId();
            current = collectionRepository.findById(parentId)
                    .orElseThrow(CollectionNotFoundException::new);
        }
        return depth;
    }

    // NFD decomposition separates base characters from diacritics so \p{M} can strip them.
    // e.g. "Pojistná hodnota" → "pojistna_hodnota"
    private static String generateKey(String name) {
        String normalized = Normalizer.normalize(name, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return normalized.toLowerCase()
                .replaceAll("[^a-z0-9]+", "_")
                .replaceAll("^_|_$", "");
    }
}
