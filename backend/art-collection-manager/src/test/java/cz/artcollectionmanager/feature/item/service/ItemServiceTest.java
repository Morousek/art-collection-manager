package cz.artcollectionmanager.feature.item.service;

import cz.artcollectionmanager.common.dto.PageResponse;
import cz.artcollectionmanager.common.storage.StorageService;
import cz.artcollectionmanager.common.tenant.TenantContext;
import cz.artcollectionmanager.feature.collection.exception.CollectionNotFoundException;
import cz.artcollectionmanager.feature.collection.model.AttributeDataType;
import cz.artcollectionmanager.feature.collection.model.Collection;
import cz.artcollectionmanager.feature.collection.model.CollectionAttribute;
import cz.artcollectionmanager.feature.collection.model.CollectionAttributeOption;
import cz.artcollectionmanager.feature.collection.model.CollectionType;
import cz.artcollectionmanager.feature.collection.repository.CollectionAttributeRepository;
import cz.artcollectionmanager.feature.collection.repository.CollectionRepository;
import cz.artcollectionmanager.feature.creator.repository.ItemCreatorRepository;
import cz.artcollectionmanager.feature.document.model.ItemDocument;
import cz.artcollectionmanager.feature.document.repository.ItemDocumentRepository;
import cz.artcollectionmanager.feature.item.dto.CreateItemRequest;
import cz.artcollectionmanager.feature.item.dto.ItemListItemResponse;
import cz.artcollectionmanager.feature.item.dto.ItemSearchParams;
import cz.artcollectionmanager.feature.item.dto.TransferItemRequest;
import cz.artcollectionmanager.feature.item.dto.TransferItemResponse;
import cz.artcollectionmanager.feature.item.dto.UpdateItemRequest;
import cz.artcollectionmanager.feature.item.exception.InvalidItemCustomValuesException;
import cz.artcollectionmanager.feature.item.exception.InventoryNumberConflictException;
import cz.artcollectionmanager.feature.item.exception.ItemNotFoundException;
import cz.artcollectionmanager.feature.item.mapper.ItemMapper;
import cz.artcollectionmanager.feature.item.model.Item;
import cz.artcollectionmanager.feature.item.model.ItemPhoto;
import cz.artcollectionmanager.feature.item.repository.ItemPhotoRepository;
import cz.artcollectionmanager.feature.item.repository.ItemRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.Year;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ItemServiceTest {

    @Mock ItemRepository itemRepository;
    @Mock CollectionRepository collectionRepository;
    @Mock CollectionAttributeRepository attributeRepository;
    @Mock ItemPhotoRepository photoRepository;
    @Mock ItemDocumentRepository documentRepository;
    @Mock ItemCreatorRepository itemCreatorRepository;
    @Mock ItemMapper itemMapper;
    @Mock StorageService storageService;
    @InjectMocks ItemService service;

    static final UUID TENANT = UUID.randomUUID();
    static final UUID ITEM_ID = UUID.randomUUID();
    static final UUID COLLECTION_ID = UUID.randomUUID();

    @BeforeEach
    void setTenant() {
        TenantContext.set(TENANT);
    }

    @AfterEach
    void clearTenant() {
        TenantContext.clear();
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private static Collection collection(UUID id, UUID rootId) {
        return Collection.builder()
                .id(id)
                .name("Sbírka")
                .type(CollectionType.ARTWORK)
                .organizationId(TENANT)
                .rootCollectionId(rootId)
                .build();
    }

    private static Collection rootCollection() {
        return collection(COLLECTION_ID, COLLECTION_ID);
    }

    private static Item item(UUID id, Collection collection) {
        return Item.builder()
                .id(id)
                .organizationId(TENANT)
                .name("Obraz")
                .collection(collection)
                .build();
    }

    private static CollectionAttribute attribute(String key, AttributeDataType type, boolean required) {
        return CollectionAttribute.builder()
                .key(key)
                .name(key)
                .dataType(type)
                .required(required)
                .build();
    }

    private static CollectionAttribute selectAttribute(String key, String... allowedValues) {
        CollectionAttribute attr = CollectionAttribute.builder()
                .key(key)
                .name(key)
                .dataType(AttributeDataType.SELECT)
                .required(false)
                .options(new ArrayList<>())
                .build();
        for (String v : allowedValues) {
            attr.getOptions().add(CollectionAttributeOption.builder().value(v).label(v).build());
        }
        return attr;
    }

    // ── GetAll ────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("getAll")
    class GetAll {

        @Test
        void returnsEmptyPage_whenNoItems() {
            Pageable pageable = PageRequest.of(0, 20);
            when(itemRepository.findByOrganizationId(TENANT, pageable)).thenReturn(Page.empty(pageable));

            PageResponse<ItemListItemResponse> result = service.getAll(new ItemSearchParams(null, null), pageable);

            assertThat(result.content()).isEmpty();
            // Empty items must NOT trigger photo/creator batch queries
            verify(photoRepository, never()).findMainPhotosByItemIds(anyList());
            verify(itemCreatorRepository, never()).findAllByItemIdsWithCreators(anyList());
        }

        @Test
        void usesSearchQuery_whenProvided() {
            Pageable pageable = PageRequest.of(0, 20);
            when(itemRepository.search(eq(TENANT), eq("krajina"), any(Pageable.class)))
                    .thenReturn(Page.empty(pageable));

            service.getAll(new ItemSearchParams("krajina", null), pageable);

            verify(itemRepository).search(eq(TENANT), eq("krajina"), any(Pageable.class));
            verify(itemRepository, never()).findByOrganizationId(any(), any());
        }

        @Test
        void stripsWhitespace_inSearchQuery() {
            Pageable pageable = PageRequest.of(0, 20);
            when(itemRepository.search(eq(TENANT), eq("krajina"), any(Pageable.class)))
                    .thenReturn(Page.empty(pageable));

            service.getAll(new ItemSearchParams("  krajina  ", null), pageable);

            verify(itemRepository).search(eq(TENANT), eq("krajina"), any(Pageable.class));
        }

        @Test
        void treatsBlankQuery_asNoQuery() {
            Pageable pageable = PageRequest.of(0, 20);
            when(itemRepository.findByOrganizationId(TENANT, pageable)).thenReturn(Page.empty(pageable));

            service.getAll(new ItemSearchParams("   ", null), pageable);

            verify(itemRepository).findByOrganizationId(TENANT, pageable);
            verify(itemRepository, never()).search(any(), any(), any());
        }

        @Test
        void loadsBatchedPhotosAndCreators_forNonEmptyResults() {
            Pageable pageable = PageRequest.of(0, 20);
            Item item = item(ITEM_ID, rootCollection());
            when(itemRepository.findByOrganizationId(TENANT, pageable))
                    .thenReturn(new PageImpl<>(List.of(item), pageable, 1));
            when(photoRepository.findMainPhotosByItemIds(List.of(ITEM_ID))).thenReturn(List.of());
            when(itemCreatorRepository.findAllByItemIdsWithCreators(List.of(ITEM_ID))).thenReturn(List.of());

            service.getAll(new ItemSearchParams(null, null), pageable);

            verify(photoRepository).findMainPhotosByItemIds(List.of(ITEM_ID));
            verify(itemCreatorRepository).findAllByItemIdsWithCreators(List.of(ITEM_ID));
        }
    }

    // ── Suggest ───────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("suggest")
    class Suggest {

        @Test
        void returnsEmptyList_whenQueryNull() {
            assertThat(service.suggest(null)).isEmpty();
            verify(itemRepository, never()).suggest(any(), any());
        }

        @Test
        void returnsEmptyList_whenQueryBlank() {
            assertThat(service.suggest("   ")).isEmpty();
            verify(itemRepository, never()).suggest(any(), any());
        }

        @Test
        void delegatesToRepository_withStrippedQuery() {
            when(itemRepository.suggest(TENANT, "krajina")).thenReturn(List.of());

            service.suggest("  krajina  ");

            verify(itemRepository).suggest(TENANT, "krajina");
        }
    }

    // ── GetByCollection ───────────────────────────────────────────────────────

    @Nested
    @DisplayName("getByCollection")
    class GetByCollection {

        @Test
        void recursiveTrue_callsRecursiveQuery() {
            Pageable pageable = PageRequest.of(0, 20);
            when(collectionRepository.findByIdAndOrganizationId(COLLECTION_ID, TENANT))
                    .thenReturn(Optional.of(rootCollection()));
            when(itemRepository.findByCollectionIdRecursive(eq(COLLECTION_ID), eq(TENANT), any(Pageable.class)))
                    .thenReturn(Page.empty(pageable));

            service.getByCollection(COLLECTION_ID, true, pageable);

            verify(itemRepository).findByCollectionIdRecursive(eq(COLLECTION_ID), eq(TENANT), any(Pageable.class));
            verify(itemRepository, never()).findByCollectionIdAndOrganizationId(any(), any(), any());
        }

        @Test
        void recursiveFalse_callsDirectQuery() {
            Pageable pageable = PageRequest.of(0, 20);
            when(collectionRepository.findByIdAndOrganizationId(COLLECTION_ID, TENANT))
                    .thenReturn(Optional.of(rootCollection()));
            when(itemRepository.findByCollectionIdAndOrganizationId(COLLECTION_ID, TENANT, pageable))
                    .thenReturn(Page.empty(pageable));

            service.getByCollection(COLLECTION_ID, false, pageable);

            verify(itemRepository).findByCollectionIdAndOrganizationId(COLLECTION_ID, TENANT, pageable);
            verify(itemRepository, never()).findByCollectionIdRecursive(any(UUID.class), any(UUID.class), any(Pageable.class));
        }

        @Test
        void throwsCollectionNotFound_whenWrongTenant() {
            when(collectionRepository.findByIdAndOrganizationId(COLLECTION_ID, TENANT))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.getByCollection(COLLECTION_ID, false, PageRequest.of(0, 20)))
                    .isInstanceOf(CollectionNotFoundException.class);
        }
    }

    // ── GetById ───────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("getById")
    class GetById {

        @Test
        void returnsResponse_withCreators() {
            Item item = item(ITEM_ID, rootCollection());
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item));
            when(itemCreatorRepository.findByItemIdWithCreator(ITEM_ID)).thenReturn(List.of());

            service.getById(ITEM_ID);

            verify(itemMapper).toResponse(eq(item), any());
        }

        @Test
        void throwsItemNotFound_whenWrongTenant() {
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.getById(ITEM_ID))
                    .isInstanceOf(ItemNotFoundException.class);
        }
    }

    // ── Create ────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("create")
    class Create {

        @Test
        void createsItem_withFields() {
            when(collectionRepository.findByIdAndOrganizationId(COLLECTION_ID, TENANT))
                    .thenReturn(Optional.of(rootCollection()));
            when(itemRepository.save(any(Item.class))).thenAnswer(inv -> inv.getArgument(0));

            ArgumentCaptor<Item> captor = ArgumentCaptor.forClass(Item.class);
            service.create(COLLECTION_ID, new CreateItemRequest("Krajina", "2026-001", null));
            verify(itemRepository).save(captor.capture());

            Item saved = captor.getValue();
            assertThat(saved.getOrganizationId()).isEqualTo(TENANT);
            assertThat(saved.getName()).isEqualTo("Krajina");
            assertThat(saved.getInventoryNumber()).isEqualTo("2026-001");
            assertThat(saved.getCollection().getId()).isEqualTo(COLLECTION_ID);
            assertThat(saved.getCustomValues()).isEmpty();
        }

        @Test
        void throwsCollectionNotFound_whenCollectionWrongTenant() {
            when(collectionRepository.findByIdAndOrganizationId(COLLECTION_ID, TENANT))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.create(COLLECTION_ID,
                    new CreateItemRequest("Krajina", null, null)))
                    .isInstanceOf(CollectionNotFoundException.class);
            verify(itemRepository, never()).save(any());
        }

        @Test
        void allowsNullInventoryNumber_skippingUniquenessCheck() {
            when(collectionRepository.findByIdAndOrganizationId(COLLECTION_ID, TENANT))
                    .thenReturn(Optional.of(rootCollection()));
            when(itemRepository.save(any(Item.class))).thenAnswer(inv -> inv.getArgument(0));

            service.create(COLLECTION_ID, new CreateItemRequest("Bez čísla", null, null));

            verify(itemRepository, never()).existsByOrganizationIdAndInventoryNumberAndIdNot(any(), any(), any());
        }

        @Test
        void throwsInventoryNumberConflict_whenDuplicateInOrg() {
            when(collectionRepository.findByIdAndOrganizationId(COLLECTION_ID, TENANT))
                    .thenReturn(Optional.of(rootCollection()));
            when(itemRepository.existsByOrganizationIdAndInventoryNumberAndIdNot(
                    eq(TENANT), eq("2026-001"), any(UUID.class))).thenReturn(true);

            assertThatThrownBy(() -> service.create(COLLECTION_ID,
                    new CreateItemRequest("Krajina", "2026-001", null)))
                    .isInstanceOf(InventoryNumberConflictException.class);
            verify(itemRepository, never()).save(any());
        }
    }

    // ── Update ────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("update")
    class Update {

        @Test
        void updatesNameAndInventoryNumber() {
            Item item = item(ITEM_ID, rootCollection());
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item));
            when(itemRepository.save(item)).thenReturn(item);
            when(itemCreatorRepository.findByItemIdWithCreator(ITEM_ID)).thenReturn(List.of());

            service.update(ITEM_ID, new UpdateItemRequest("Nový název", "2026-002", null));

            assertThat(item.getName()).isEqualTo("Nový název");
            assertThat(item.getInventoryNumber()).isEqualTo("2026-002");
        }

        @Test
        void throwsInventoryNumberConflict_excludingSelf() {
            Item item = item(ITEM_ID, rootCollection());
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item));
            // Self-exclusion: passing item ID as exclude must be honored
            when(itemRepository.existsByOrganizationIdAndInventoryNumberAndIdNot(
                    TENANT, "2026-001", ITEM_ID)).thenReturn(true);

            assertThatThrownBy(() -> service.update(ITEM_ID,
                    new UpdateItemRequest("Obraz", "2026-001", null)))
                    .isInstanceOf(InventoryNumberConflictException.class);
            verify(itemRepository, never()).save(any());
        }

        @Test
        void allowsKeepingSameInventoryNumber() {
            // Self-exclusion: own inventory number must not be reported as conflict
            Item item = item(ITEM_ID, rootCollection());
            item.setInventoryNumber("2026-001");
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item));
            when(itemRepository.existsByOrganizationIdAndInventoryNumberAndIdNot(
                    TENANT, "2026-001", ITEM_ID)).thenReturn(false);
            when(itemRepository.save(item)).thenReturn(item);
            when(itemCreatorRepository.findByItemIdWithCreator(ITEM_ID)).thenReturn(List.of());

            service.update(ITEM_ID, new UpdateItemRequest("Obraz", "2026-001", null));

            verify(itemRepository).save(item);
        }

        @Test
        void rejectsUnknownCustomValueKey() {
            Collection col = rootCollection();
            Item item = item(ITEM_ID, col);
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item));
            when(attributeRepository.findByCollectionIdOrderByPosition(col.getRootCollectionId()))
                    .thenReturn(List.of(attribute("width_mm", AttributeDataType.NUMBER, false)));

            assertThatThrownBy(() -> service.update(ITEM_ID,
                    new UpdateItemRequest("Obraz", null, Map.of("unknown", "value"))))
                    .isInstanceOf(InvalidItemCustomValuesException.class);
        }

        @Test
        void rejectsInvalidNumberType() {
            Collection col = rootCollection();
            Item item = item(ITEM_ID, col);
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item));
            when(attributeRepository.findByCollectionIdOrderByPosition(col.getRootCollectionId()))
                    .thenReturn(List.of(attribute("width_mm", AttributeDataType.NUMBER, false)));

            assertThatThrownBy(() -> service.update(ITEM_ID,
                    new UpdateItemRequest("Obraz", null, Map.of("width_mm", "not-a-number"))))
                    .isInstanceOf(InvalidItemCustomValuesException.class);
        }

        @Test
        void rejectsInvalidDateFormat() {
            Collection col = rootCollection();
            Item item = item(ITEM_ID, col);
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item));
            when(attributeRepository.findByCollectionIdOrderByPosition(col.getRootCollectionId()))
                    .thenReturn(List.of(attribute("date", AttributeDataType.DATE, false)));

            assertThatThrownBy(() -> service.update(ITEM_ID,
                    new UpdateItemRequest("Obraz", null, Map.of("date", "yesterday"))))
                    .isInstanceOf(InvalidItemCustomValuesException.class);
        }

        @Test
        void rejectsInvalidSelectOption() {
            Collection col = rootCollection();
            Item item = item(ITEM_ID, col);
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item));
            when(attributeRepository.findByCollectionIdOrderByPosition(col.getRootCollectionId()))
                    .thenReturn(List.of(selectAttribute("technique", "oil", "watercolor")));

            assertThatThrownBy(() -> service.update(ITEM_ID,
                    new UpdateItemRequest("Obraz", null, Map.of("technique", "spray"))))
                    .isInstanceOf(InvalidItemCustomValuesException.class);
        }

        @Test
        void rejectsNonBoolean_forBooleanType() {
            Collection col = rootCollection();
            Item item = item(ITEM_ID, col);
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item));
            when(attributeRepository.findByCollectionIdOrderByPosition(col.getRootCollectionId()))
                    .thenReturn(List.of(attribute("framed", AttributeDataType.BOOLEAN, false)));

            assertThatThrownBy(() -> service.update(ITEM_ID,
                    new UpdateItemRequest("Obraz", null, Map.of("framed", "yes"))))
                    .isInstanceOf(InvalidItemCustomValuesException.class);
        }

        @Test
        void requiresRequiredCustomValue_whenMissing() {
            Collection col = rootCollection();
            Item item = item(ITEM_ID, col);
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item));
            when(attributeRepository.findByCollectionIdOrderByPosition(col.getRootCollectionId()))
                    .thenReturn(List.of(attribute("width_mm", AttributeDataType.NUMBER, true)));

            assertThatThrownBy(() -> service.update(ITEM_ID,
                    new UpdateItemRequest("Obraz", null, Map.of())))
                    .isInstanceOf(InvalidItemCustomValuesException.class);
        }

        @Test
        void requiresRequiredCustomValue_whenBlank() {
            // Blank string counts as "empty" — required validation must fail
            Collection col = rootCollection();
            Item item = item(ITEM_ID, col);
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item));
            when(attributeRepository.findByCollectionIdOrderByPosition(col.getRootCollectionId()))
                    .thenReturn(List.of(attribute("description", AttributeDataType.TEXT, true)));

            assertThatThrownBy(() -> service.update(ITEM_ID,
                    new UpdateItemRequest("Obraz", null, Map.of("description", "   "))))
                    .isInstanceOf(InvalidItemCustomValuesException.class);
        }

        @Test
        void acceptsNumberAsString_andConvertsToBigDecimal() {
            Collection col = rootCollection();
            Item item = item(ITEM_ID, col);
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item));
            when(attributeRepository.findByCollectionIdOrderByPosition(col.getRootCollectionId()))
                    .thenReturn(List.of(attribute("width_mm", AttributeDataType.NUMBER, false)));
            when(itemRepository.save(item)).thenReturn(item);
            when(itemCreatorRepository.findByItemIdWithCreator(ITEM_ID)).thenReturn(List.of());

            service.update(ITEM_ID,
                    new UpdateItemRequest("Obraz", null, Map.of("width_mm", "42.5")));

            assertThat(item.getCustomValues().get("width_mm"))
                    .isInstanceOf(BigDecimal.class)
                    .isEqualTo(new BigDecimal("42.5"));
        }

        @Test
        void acceptsNumberInstance_andConvertsToBigDecimal() {
            Collection col = rootCollection();
            Item item = item(ITEM_ID, col);
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item));
            when(attributeRepository.findByCollectionIdOrderByPosition(col.getRootCollectionId()))
                    .thenReturn(List.of(attribute("width_mm", AttributeDataType.NUMBER, false)));
            when(itemRepository.save(item)).thenReturn(item);
            when(itemCreatorRepository.findByItemIdWithCreator(ITEM_ID)).thenReturn(List.of());

            service.update(ITEM_ID,
                    new UpdateItemRequest("Obraz", null, Map.of("width_mm", 42)));

            assertThat(item.getCustomValues().get("width_mm")).isEqualTo(new BigDecimal("42"));
        }

        @Test
        void skipsBlankAndNullValues_inNormalization() {
            // Empty/blank optional values are silently skipped (not stored, not errored)
            Collection col = rootCollection();
            Item item = item(ITEM_ID, col);
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item));
            when(attributeRepository.findByCollectionIdOrderByPosition(col.getRootCollectionId()))
                    .thenReturn(List.of(attribute("description", AttributeDataType.TEXT, false)));
            when(itemRepository.save(item)).thenReturn(item);
            when(itemCreatorRepository.findByItemIdWithCreator(ITEM_ID)).thenReturn(List.of());

            HashMap<String, Object> values = new HashMap<>();
            values.put("description", "   ");
            service.update(ITEM_ID, new UpdateItemRequest("Obraz", null, values));

            assertThat(item.getCustomValues()).doesNotContainKey("description");
        }

        @Test
        void normalizesValidDate_toIsoString() {
            Collection col = rootCollection();
            Item item = item(ITEM_ID, col);
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item));
            when(attributeRepository.findByCollectionIdOrderByPosition(col.getRootCollectionId()))
                    .thenReturn(List.of(attribute("acquired_at", AttributeDataType.DATE, false)));
            when(itemRepository.save(item)).thenReturn(item);
            when(itemCreatorRepository.findByItemIdWithCreator(ITEM_ID)).thenReturn(List.of());

            service.update(ITEM_ID,
                    new UpdateItemRequest("Obraz", null, Map.of("acquired_at", "2026-04-15")));

            assertThat(item.getCustomValues().get("acquired_at")).isEqualTo("2026-04-15");
        }

        @Test
        void acceptsValidSelectOption() {
            Collection col = rootCollection();
            Item item = item(ITEM_ID, col);
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item));
            when(attributeRepository.findByCollectionIdOrderByPosition(col.getRootCollectionId()))
                    .thenReturn(List.of(selectAttribute("technique", "oil", "watercolor")));
            when(itemRepository.save(item)).thenReturn(item);
            when(itemCreatorRepository.findByItemIdWithCreator(ITEM_ID)).thenReturn(List.of());

            service.update(ITEM_ID,
                    new UpdateItemRequest("Obraz", null, Map.of("technique", "oil")));

            assertThat(item.getCustomValues().get("technique")).isEqualTo("oil");
        }

        @Test
        void throwsItemNotFound_whenWrongTenant() {
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.update(ITEM_ID,
                    new UpdateItemRequest("Obraz", null, null)))
                    .isInstanceOf(ItemNotFoundException.class);
        }

        @Test
        void leavesCustomValues_whenRequestCustomValuesNull() {
            // null customValues means "don't change" — original values remain untouched
            Collection col = rootCollection();
            Item item = item(ITEM_ID, col);
            item.getCustomValues().put("preserved", "value");
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item));
            when(itemRepository.save(item)).thenReturn(item);
            when(itemCreatorRepository.findByItemIdWithCreator(ITEM_ID)).thenReturn(List.of());

            service.update(ITEM_ID, new UpdateItemRequest("Obraz", null, null));

            assertThat(item.getCustomValues()).containsEntry("preserved", "value");
            verify(attributeRepository, never()).findByCollectionIdOrderByPosition(any());
        }
    }

    // ── Delete ────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("delete")
    class Delete {

        @Test
        void removesStorageObjectsAndDeletesItem_whenNoTransactionSynchronizationIsActive() {
            Item item = item(ITEM_ID, rootCollection());
            ItemPhoto photo = ItemPhoto.builder().storageKey("photos/item/photo").build();
            ItemDocument document = ItemDocument.builder().storageKey("documents/item/document").build();
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item));
            when(photoRepository.findByItemIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(List.of(photo));
            when(documentRepository.findByItemIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(List.of(document));

            service.delete(ITEM_ID);

            verify(storageService).deleteWithVariants(eq("photos/item/photo"), any());
            verify(storageService).deleteFile("documents/item/document");
            verify(itemRepository).delete(item);
        }

        @Test
        void deletesAllVariantNames_whenRemovingPhoto() {
            // All PhotoVariant.values() must be passed as variant names
            Item item = item(ITEM_ID, rootCollection());
            ItemPhoto photo = ItemPhoto.builder().storageKey("photos/item/photo").build();
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item));
            when(photoRepository.findByItemIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(List.of(photo));
            when(documentRepository.findByItemIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(List.of());

            service.delete(ITEM_ID);

            verify(storageService).deleteWithVariants(eq("photos/item/photo"), argThat(variants -> {
                assertThat(variants).containsExactlyInAnyOrder("thumb", "md", "lg");
                return true;
            }));
        }

        @Test
        void ignoresAttachmentsWithoutStorageKey() {
            Item item = item(ITEM_ID, rootCollection());
            ItemPhoto photo = ItemPhoto.builder().storageKey(null).build();
            ItemDocument document = ItemDocument.builder().storageKey(null).build();
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item));
            when(photoRepository.findByItemIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(List.of(photo));
            when(documentRepository.findByItemIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(List.of(document));

            service.delete(ITEM_ID);

            verify(storageService, never()).deleteWithVariants(any(), any());
            verify(storageService, never()).deleteFile(any());
            verify(itemRepository).delete(item);
        }

        @Test
        void throwsItemNotFound_whenWrongTenant() {
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.delete(ITEM_ID))
                    .isInstanceOf(ItemNotFoundException.class);
        }
    }

    // ── SuggestInventoryNumber ────────────────────────────────────────────────

    @Nested
    @DisplayName("suggestInventoryNumber")
    class SuggestInventoryNumberTest {

        @Test
        void formatsAsYYYY_NNN_withZeroPadding() {
            when(itemRepository.findMaxInventorySequenceForYear(eq(TENANT), anyString())).thenReturn(7);

            String suggested = service.suggestInventoryNumber();

            assertThat(suggested).matches("\\d{4}-008");
            verify(itemRepository).findMaxInventorySequenceForYear(TENANT, Year.now().getValue() + "-");
        }

        @Test
        void incrementsBeyond999_withoutTruncation() {
            when(itemRepository.findMaxInventorySequenceForYear(eq(TENANT), anyString())).thenReturn(1234);

            String suggested = service.suggestInventoryNumber();

            assertThat(suggested).endsWith("-1235");
        }
    }

    // ── Transfer ──────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("transfer")
    class Transfer {

        @Test
        void movesItem_withoutWarnings_whenSameRoot() {
            UUID sourceCol = UUID.randomUUID();
            UUID targetCol = UUID.randomUUID();
            UUID rootId = UUID.randomUUID();
            Collection source = collection(sourceCol, rootId);
            Collection target = collection(targetCol, rootId);
            Item item = item(ITEM_ID, source);
            item.getCustomValues().put("width_mm", 42);
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item));
            when(collectionRepository.findByIdAndOrganizationId(targetCol, TENANT))
                    .thenReturn(Optional.of(target));

            TransferItemResponse response = service.transfer(ITEM_ID, new TransferItemRequest(targetCol));

            assertThat(response.warnings()).isEmpty();
            assertThat(item.getCollection().getId()).isEqualTo(targetCol);
            // Same root → no need to query target attributes
            verify(attributeRepository, never()).findByCollectionIdOrderByPosition(any());
        }

        @Test
        void warnsAboutUnmappedAttributes_whenDifferentRoot() {
            UUID sourceCol = UUID.randomUUID();
            UUID sourceRoot = UUID.randomUUID();
            UUID targetCol = UUID.randomUUID();
            UUID targetRoot = UUID.randomUUID();
            Collection source = collection(sourceCol, sourceRoot);
            Collection target = collection(targetCol, targetRoot);
            Item item = item(ITEM_ID, source);
            item.getCustomValues().put("width_mm", 100);
            item.getCustomValues().put("technique", "oil");
            item.getCustomValues().put("description", "Krajina");
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item));
            when(collectionRepository.findByIdAndOrganizationId(targetCol, TENANT))
                    .thenReturn(Optional.of(target));
            // Target root only has "description" → width_mm and technique are unmapped
            when(attributeRepository.findByCollectionIdOrderByPosition(targetRoot))
                    .thenReturn(List.of(attribute("description", AttributeDataType.TEXT, false)));

            TransferItemResponse response = service.transfer(ITEM_ID, new TransferItemRequest(targetCol));

            assertThat(response.warnings()).hasSize(2);
            // Sorted alphabetically: technique, width_mm
            assertThat(response.warnings().get(0)).contains("technique");
            assertThat(response.warnings().get(1)).contains("width_mm");
            assertThat(item.getCollection().getId()).isEqualTo(targetCol);
        }

        @Test
        void noWarnings_whenAllAttributesMappedInTarget() {
            UUID sourceCol = UUID.randomUUID();
            UUID targetCol = UUID.randomUUID();
            UUID targetRoot = UUID.randomUUID();
            Collection source = collection(sourceCol, UUID.randomUUID());
            Collection target = collection(targetCol, targetRoot);
            Item item = item(ITEM_ID, source);
            item.getCustomValues().put("description", "Krajina");
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item));
            when(collectionRepository.findByIdAndOrganizationId(targetCol, TENANT))
                    .thenReturn(Optional.of(target));
            when(attributeRepository.findByCollectionIdOrderByPosition(targetRoot))
                    .thenReturn(List.of(attribute("description", AttributeDataType.TEXT, false)));

            TransferItemResponse response = service.transfer(ITEM_ID, new TransferItemRequest(targetCol));

            assertThat(response.warnings()).isEmpty();
        }

        @Test
        void throwsItemNotFound_whenWrongTenant() {
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.transfer(ITEM_ID, new TransferItemRequest(UUID.randomUUID())))
                    .isInstanceOf(ItemNotFoundException.class);
        }

        @Test
        void throwsCollectionNotFound_whenTargetWrongTenant() {
            UUID targetCol = UUID.randomUUID();
            Item item = item(ITEM_ID, rootCollection());
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item));
            when(collectionRepository.findByIdAndOrganizationId(targetCol, TENANT))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.transfer(ITEM_ID, new TransferItemRequest(targetCol)))
                    .isInstanceOf(CollectionNotFoundException.class);
            verify(itemRepository, never()).save(any());
        }
    }
}
